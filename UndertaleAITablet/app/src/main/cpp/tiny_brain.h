#pragma once

#include <cstdint>
#include <vector>
#include <string>

namespace utai {

static constexpr int kStateDim = 48;
static constexpr int kH1Dim = 64;
static constexpr int kH2Dim = 48;
static constexpr int kActionDim = 7; // UP, DOWN, LEFT, RIGHT, Z, X, C

enum ActionBit : int {
    ACT_UP    = 0,
    ACT_DOWN  = 1,
    ACT_LEFT  = 2,
    ACT_RIGHT = 3,
    ACT_Z     = 4,
    ACT_X     = 5,
    ACT_C     = 6
};

struct Sample {
    float state[kStateDim];
    uint8_t actionMask; // bits 0..6
    float weight;
};

struct TrainMetrics {
    int epochsCompleted = 0;
    int samplesUsed = 0;
    float lastLoss = 0.0f;
    float lastAccuracy = 0.0f;
    int totalTrainedSteps = 0;
};

class TinyBrain {
public:
    TinyBrain();

    void resetWeights(uint32_t seed = 1337u);
    void resetTemporalState();

    // Fast inference (< 10 us). Returns action bitmask (bits 0..6) and fills probs[0..6].
    uint8_t infer(const float state[kStateDim], float outProbs[kActionDim], uint32_t frameCounter, bool usePriorBlend = true);

    // Compute analytical Undertale prior probabilities [0..1] for each button
    static void computePriorPolicy(const float state[kStateDim], float priorProbs[kActionDim], uint32_t frameCounter);

    // Add recorded human gameplay sample
    void recordSample(const float state[kStateDim], uint8_t actionMask, float weight);
    void clearSamples();
    int sampleCount() const { return static_cast<int>(replayBuffer_.size()); }

    // Run AdamW behavioral cloning over recorded samples
    TrainMetrics train(int epochs, float learningRate = 0.0025f);
    std::vector<Sample> snapshotSamples() const { return replayBuffer_; }
    void replaceSamplesAndTrain(const std::vector<Sample>& samples, int epochs, float learningRate = 0.0025f);
    void copyTrainedWeightsFrom(const TinyBrain& other);

    // Portable .utbrain serialization (for sharing AI across tablets)
    bool saveBrain(const std::string& path) const;
    bool loadBrain(const std::string& path);
    bool loadBrainFromMemory(const uint8_t* data, size_t size);

    // Replay dataset persistence (.utrec)
    bool saveReplay(const std::string& path) const;
    bool loadReplay(const std::string& path);

    float priorBlend() const { return priorBlend_; }
    void setPriorBlend(float b) { priorBlend_ = b; }
    int totalTrainedSteps() const { return totalTrainedSteps_; }
    float lastLoss() const { return lastLoss_; }
    float lastAccuracy() const { return lastAccuracy_; }

private:
    static constexpr int kW1Size = kStateDim * kH1Dim; // 3072
    static constexpr int kW2Size = kH1Dim * kH2Dim;    // 3072
    static constexpr int kW3Size = kH2Dim * kActionDim; // 336
    static constexpr int kTotalParams = kW1Size + kH1Dim + kW2Size + kH2Dim + kW3Size + kActionDim; // 6599
    static constexpr size_t kMaxReplaySamples = 24000;

    float params_[kTotalParams];
    float adamM_[kTotalParams];
    float adamV_[kTotalParams];
    float temporalH1_[kH1Dim];

    float priorBlend_ = 0.45f; // Weight given to neural net vs prior (increases as trained)
    int totalTrainedSteps_ = 0;
    float lastLoss_ = 0.0f;
    float lastAccuracy_ = 0.0f;
    int adamT_ = 0;

    std::vector<Sample> replayBuffer_;
    size_t replayWriteIdx_ = 0;

    void forwardRaw(const float state[kStateDim], float h1Out[kH1Dim], float h2Out[kH2Dim], float logitsOut[kActionDim], bool updateTemporal);
};

} // namespace utai
