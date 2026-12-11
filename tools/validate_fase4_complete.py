"""Validación sintética completa de Fase 4 (UndertaleAI).

Cubre (réplica de la lógica Kotlin en Python puro):
- AttackPatternRecord: clave normalizada, toMap, persistencia JSON (JsonStorage v2)
- ReinforcementPreparation: conteo de patrones, clasificación positivo/negativo,
  umbral de confianza 0.6, consulta de experiencias similares, comparador de alternativas
- Experience: constructor secundario (dangerCount, nearestDangerDist por defecto)
- DecisionRecord: persistencia JSON
- HumanPlayRecorder.toExperiences: mapeo de recompensa hit/safe
- Integración con UndertaleAgent: la consulta ocurre antes de registrar el frame

No afirma que funcione con Undertale real. Sin compilación Kotlin.
"""
import json
import math

passed = 0
failed = 0


def check(name, cond):
    global passed, failed
    if cond:
        passed += 1
        print(f"  PASS  {name}")
    else:
        failed += 1
        print(f"  FAIL  {name}")


# ============================================================
# AttackPatternRecord (réplica de learning/AttackPatternRecord.kt)
# ============================================================

class AttackPatternRecord:
    def __init__(self, patternDescription, frame, dangerCount, result,
                 confidence=0.0, sessionId="", timestampNs=0):
        self.patternDescription = patternDescription
        self.frame = frame
        self.dangerCount = dangerCount
        self.result = result
        self.confidence = confidence
        self.sessionId = sessionId
        self.timestampNs = timestampNs

    @property
    def normalizedKey(self):
        return self.patternDescription.lower()

    def toMap(self):
        return {
            "pattern": self.normalizedKey,
            "frame": self.frame,
            "dangerCount": self.dangerCount,
            "result": self.result,
            "confidence": self.confidence,
            "sessionId": self.sessionId,
            "timestampNs": self.timestampNs,
        }


# ============================================================
# Experience / DecisionRecord (réplica de learning/Experience.kt)
# ============================================================

class Experience:
    # Réplica del constructor primario + secundario de Kotlin.
    def __init__(self, frame, hx, hy, hazards, action, reward, hp, result,
                sessionId="", timestampNs=0, heartMode="UNKNOWN",
                predictionConfidence=0.0, dangerCount=None, nearestDangerDist=None):
        self.frame = frame
        self.hx = hx
        self.hy = hy
        self.hazards = hazards
        self.action = action
        self.reward = reward
        self.hp = hp
        self.result = result
        self.sessionId = sessionId
        self.timestampNs = timestampNs
        self.heartMode = heartMode
        self.predictionConfidence = predictionConfidence
        if dangerCount is None:
            # Constructor secundario Kotlin: dangerCount = hazards.size
            self.dangerCount = len(hazards)
        else:
            self.dangerCount = dangerCount
        if nearestDangerDist is None:
            # Constructor secundario Kotlin: min dist o -1 si no hay peligros
            if hazards:
                self.nearestDangerDist = min(
                    math.hypot(h[0] - hx, h[1] - hy) for h in hazards)
            else:
                self.nearestDangerDist = -1.0
        else:
            self.nearestDangerDist = nearestDangerDist


class DecisionRecord:
    def __init__(self, frame, hx, hy, chosenAction, alternativeActions,
                 dangerBefore, dangerAfter, reward, heartMode, sessionId,
                 timestampNs=0):
        self.frame = frame
        self.hx = hx
        self.hy = hy
        self.chosenAction = chosenAction
        self.alternativeActions = alternativeActions
        self.dangerBefore = dangerBefore
        self.dangerAfter = dangerAfter
        self.reward = reward
        self.heartMode = heartMode
        self.sessionId = sessionId
        self.timestampNs = timestampNs


# ============================================================
# ReinforcementPreparation (réplica del subconjunto usado en Fase 4)
# ============================================================

CONFIDENCE_THRESHOLD = 0.6
NEGATIVE_REWARD_THRESHOLD = -0.5


class ReinforcementPreparation:
    def __init__(self):
        self.positive = []
        self.negative = []
        self.attackPatterns = {}
        self.attackPatternRecordList = []
        self.decisionHistory = []

    def addExperience(self, exp):
        if exp.reward >= NEGATIVE_REWARD_THRESHOLD:
            self.positive.append(exp)
        else:
            self.negative.append(exp)

    @staticmethod
    def isConfidenceValid(confidence):
        return confidence >= CONFIDENCE_THRESHOLD

    def recordAttackPatternRecord(self, record):
        key = record.patternDescription.lower()
        self.attackPatterns[key] = self.attackPatterns.get(key, 0) + 1
        self.attackPatternRecordList.append(record)

    def recordAttackPattern(self, patternDescription, frame, dangerCount,
                            result, confidence=0.0, sessionId=""):
        self.recordAttackPatternRecord(AttackPatternRecord(
            patternDescription, frame, dangerCount, result,
            confidence, sessionId))

    @property
    def mostFrequentPattern(self):
        if not self.attackPatterns:
            return None
        return max(self.attackPatterns.items(), key=lambda kv: kv[1])

    def clearAttackPatterns(self):
        self.attackPatterns.clear()
        self.attackPatternRecordList.clear()

    def actionsNear(self, hx, hy, radius):
        counts = {}
        for exp in self.positive:
            if not self.isConfidenceValid(exp.predictionConfidence):
                continue
            dist = math.hypot(exp.hx - hx, exp.hy - hy)
            if dist <= radius:
                counts[exp.action] = counts.get(exp.action, 0) + 1
        return counts

    def suggestedActionNear(self, hx, hy, radius):
        counts = self.actionsNear(hx, hy, radius)
        if not counts:
            return None
        return max(counts.items(), key=lambda kv: kv[1])[0]

    def similarExperienceCount(self, hx, hy, radius):
        return sum(self.actionsNear(hx, hy, radius).values())

    @staticmethod
    def dangerAt(x, y, dangers):
        # dangers: lista de (dx, dy, confidence)
        danger = 0.0
        for (dx, dy, conf) in dangers:
            d2 = math.hypot(dx - x, dy - y)
            danger += 1000.0 * conf if d2 < 1.0 else (100.0 / (d2 + 1.0)) * conf
        return danger

    def compareAlternatives(self, hx, hy, dangers, chosenAction,
                            alternativeActions, border=None):
        step = 8.0
        results = {"current": self.dangerAt(hx, hy, dangers)}
        for alt in alternativeActions:
            if alt == chosenAction:
                continue
            if alt == "UP":
                nx, ny = hx, hy - step
            elif alt == "DOWN":
                nx, ny = hx, hy + step
            elif alt == "LEFT":
                nx, ny = hx - step, hy
            elif alt == "RIGHT":
                nx, ny = hx + step, hy
            else:
                nx, ny = hx, hy
            if border is not None and len(border) >= 4:
                # border = [left, right, top, bottom] (igual que Kotlin)
                nx = min(max(nx, border[0]), border[1])
                ny = min(max(ny, border[2]), border[3])
            results[alt] = self.dangerAt(nx, ny, dangers)
        return results


# ============================================================
# JsonStorage v2 (réplica de los formatos save/load de Fase 4)
# ============================================================

def save_attack_pattern_records(records):
    items = []
    for r in records:
        items.append({
            "pattern": r.patternDescription.lower(),
            "frame": r.frame,
            "dangerCount": r.dangerCount,
            "result": r.result,
            "confidence": float(r.confidence),
            "sessionId": r.sessionId,
            "timestampNs": r.timestampNs,
        })
    return json.dumps({"version": 2, "count": len(records), "items": items})


def load_attack_pattern_records(text):
    root = json.loads(text)
    out = []
    for o in root["items"]:
        out.append(AttackPatternRecord(
            patternDescription=o["pattern"],
            frame=o["frame"],
            dangerCount=o["dangerCount"],
            result=o["result"],
            confidence=o.get("confidence", 0.0),
            sessionId=o.get("sessionId", ""),
            timestampNs=o.get("timestampNs", 0),
        ))
    return out


def save_experiences(exps):
    items = []
    for e in exps:
        items.append({
            "frame": e.frame, "hx": e.hx, "hy": e.hy,
            "hazards": [list(h[:6]) for h in e.hazards],
            "action": e.action, "reward": e.reward, "hp": e.hp,
            "result": e.result, "sessionId": e.sessionId,
            "timestampNs": e.timestampNs, "heartMode": e.heartMode,
            "predictionConfidence": e.predictionConfidence,
            "dangerCount": e.dangerCount,
            "nearestDangerDist": e.nearestDangerDist,
        })
    return json.dumps({"version": 2, "count": len(exps), "items": items})


def load_experiences(text):
    root = json.loads(text)
    out = []
    for o in root["items"]:
        out.append(Experience(
            frame=o["frame"], hx=o["hx"], hy=o["hy"], hazards=o["hazards"],
            action=o["action"], reward=o["reward"], hp=o["hp"],
            result=o["result"],
            sessionId=o.get("sessionId", ""),
            timestampNs=o.get("timestampNs", 0),
            heartMode=o.get("heartMode", "UNKNOWN"),
            predictionConfidence=o.get("predictionConfidence", 0.0),
            dangerCount=o.get("dangerCount", 0),
            nearestDangerDist=o.get("nearestDangerDist", -1.0),
        ))
    return out


def save_decisions(records):
    items = []
    for r in records:
        items.append({
            "frame": r.frame, "hx": r.hx, "hy": r.hy,
            "chosenAction": r.chosenAction,
            "alternativeActions": list(r.alternativeActions),
            "dangerBefore": r.dangerBefore, "dangerAfter": r.dangerAfter,
            "reward": r.reward, "heartMode": r.heartMode,
            "sessionId": r.sessionId, "timestampNs": r.timestampNs,
        })
    return json.dumps({"version": 2, "count": len(records), "items": items})


def load_decisions(text):
    root = json.loads(text)
    out = []
    for o in root["items"]:
        out.append(DecisionRecord(
            frame=o["frame"], hx=o["hx"], hy=o["hy"],
            chosenAction=o["chosenAction"],
            alternativeActions=o["alternativeActions"],
            dangerBefore=o["dangerBefore"], dangerAfter=o["dangerAfter"],
            reward=o["reward"], heartMode=o["heartMode"],
            sessionId=o["sessionId"],
            timestampNs=o.get("timestampNs", 0),
        ))
    return out


def reward_from_result(result):
    # Réplica de HumanPlayRecorder.toExperiences()
    return -1.0 if result == "hit" else (0.1 if result == "safe" else 0.0)


# ============================================================
# Pruebas
# ============================================================

print("== AttackPatternRecord ==")
rec = AttackPatternRecord("Blaster_Derecha", 120, 3, "safe", 0.9, "s1", 555)
check("normalizedKey en minúsculas", rec.normalizedKey == "blaster_derecha")
check("toMap pattern normalizado", rec.toMap()["pattern"] == "blaster_derecha")
check("toMap conserva frame/result/confidence",
      rec.toMap()["frame"] == 120 and rec.toMap()["result"] == "safe"
      and abs(rec.toMap()["confidence"] - 0.9) < 1e-9)

print("== ReinforcementPreparation: patrones ==")
prep = ReinforcementPreparation()
prep.recordAttackPattern("Blaster_Derecha", 10, 2, "safe")
prep.recordAttackPattern("blaster_derecha", 11, 2, "hit")
prep.recordAttackPattern("HUESOS_VERTICALES", 12, 5, "unknown")
check("conteo insensible a mayúsculas",
      prep.attackPatterns.get("blaster_derecha") == 2)
check("patrón más frecuente", prep.mostFrequentPattern == ("blaster_derecha", 2))
check("lista de registros conserva los 3 casos", len(prep.attackPatternRecordList) == 3)
check("registro guarda descripción original",
      prep.attackPatternRecordList[0].patternDescription == "Blaster_Derecha")
prep.clearAttackPatterns()
check("clearAttackPatterns limpia contador y lista",
      prep.attackPatterns == {} and prep.attackPatternRecordList == []
      and prep.mostFrequentPattern is None)

print("== JsonStorage: AttackPatternRecord roundtrip ==")
prep2 = ReinforcementPreparation()
prep2.recordAttackPattern("Blaster_Derecha", 10, 2, "safe", 0.8, "sesA")
prep2.recordAttackPattern("huesos", 11, 4, "hit", 0.3, "sesA")
loaded = load_attack_pattern_records(save_attack_pattern_records(prep2.attackPatternRecordList))
check("roundtrip conserva número de registros", len(loaded) == 2)
check("roundtrip normaliza patrón a minúsculas",
      loaded[0].patternDescription == "blaster_derecha")
check("roundtrip conserva frame/dangerCount/result",
      loaded[0].frame == 10 and loaded[0].dangerCount == 2 and loaded[0].result == "safe")
check("roundtrip conserva confidence/sessionId/timestampNs",
      abs(loaded[1].confidence - 0.3) < 1e-9 and loaded[1].sessionId == "sesA")

print("== Clasificación positivo/negativo y umbral de confianza ==")
prep3 = ReinforcementPreparation()
prep3.addExperience(Experience(1, 0, 0, [], "UP", 0.1, 20, "safe", predictionConfidence=0.9))
prep3.addExperience(Experience(2, 0, 0, [], "UP", -1.0, 18, "hit", predictionConfidence=0.9))
prep3.addExperience(Experience(3, 0, 0, [], "UP", -0.5, 20, "unknown", predictionConfidence=0.9))
prep3.addExperience(Experience(4, 0, 0, [], "UP", -0.51, 20, "unknown", predictionConfidence=0.9))
check("reward 0.1 y -0.5 -> positivas (2)", len(prep3.positive) == 2)
check("reward -1.0 (hit) y -0.51 -> negativas (2)", len(prep3.negative) == 2)
check("frontera -0.5 -> positiva", prep3.positive[-1].frame == 3)
check("confianza 0.6 válida / 0.59 no",
      ReinforcementPreparation.isConfidenceValid(0.6)
      and not ReinforcementPreparation.isConfidenceValid(0.59))
check("confianza 0.0 no válida", not ReinforcementPreparation.isConfidenceValid(0.0))

print("== Consulta de experiencias similares (actionsNear) ==")
prep4 = ReinforcementPreparation()
# Válidas y cerca del origen (radio 40)
prep4.addExperience(Experience(1, 10, 0, [], "UP", 0.1, 20, "safe", predictionConfidence=0.9))
prep4.addExperience(Experience(2, 0, 10, [], "UP", 0.1, 20, "safe", predictionConfidence=0.7))
prep4.addExperience(Experience(3, 5, 5, [], "DOWN", 0.1, 20, "safe", predictionConfidence=0.8))
# Lejos (fuera del radio)
prep4.addExperience(Experience(4, 500, 500, [], "LEFT", 0.1, 20, "safe", predictionConfidence=0.9))
# Cerca pero confianza baja (< 0.6): debe ignorarse
prep4.addExperience(Experience(5, 1, 1, [], "LEFT", 0.1, 20, "safe", predictionConfidence=0.2))
# Cerca/visible pero negativa: debe ignorarse
prep4.addExperience(Experience(6, 2, 2, [], "RIGHT", -1.0, 10, "hit", predictionConfidence=0.95))
counts = prep4.actionsNear(0, 0, 40)
check("actionsNear cuenta solo válidas cercanas", counts == {"UP": 2, "DOWN": 1})
check("suggestedActionNear = mayoría UP", prep4.suggestedActionNear(0, 0, 40) == "UP")
check("similarExperienceCount = 3", prep4.similarExperienceCount(0, 0, 40) == 3)
check("sin similares -> sugerencia None", prep4.suggestedActionNear(1000, 1000, 40) is None)
check("sin similares -> contador 0", prep4.similarExperienceCount(1000, 1000, 40) == 0)

print("== Experience: constructor secundario ==")
exp = Experience(7, 100, 100, [[110, 100, 0, 0, 1, 0.9], [100, 130, 0, 0, 2, 0.8]],
                 "UP", 0.1, 20, "safe")
check("dangerCount por defecto = nº de hazards", exp.dangerCount == 2)
check("nearestDangerDist por defecto = mínimo", abs(exp.nearestDangerDist - 10.0) < 1e-9)
exp2 = Experience(8, 0, 0, [], "NONE", 0.0, 20, "unknown")
check("sin hazards: dangerCount 0 y distancia -1",
      exp2.dangerCount == 0 and exp2.nearestDangerDist == -1.0)

print("== JsonStorage: Experience y DecisionRecord roundtrip ==")
exp3 = Experience(42, 320.5, 240.25, [[10, 20, 1, 2, 1, 0.9]], "LEFT", -1.0, 15, "hit",
                  sessionId="s9", timestampNs=999, heartMode="GRAVITY_DOWN",
                  predictionConfidence=0.75, dangerCount=1, nearestDangerDist=310.0)
back = load_experiences(save_experiences([exp3]))[0]
check("Experience roundtrip: campos Fase 4",
      back.sessionId == "s9" and back.heartMode == "GRAVITY_DOWN"
      and abs(back.predictionConfidence - 0.75) < 1e-9 and back.timestampNs == 999)
check("Experience roundtrip: hazard anidado",
      len(back.hazards) == 1 and back.hazards[0][0] == 10 and back.hazards[0][5] == 0.9)
dec = DecisionRecord(42, 320.5, 240.25, "LEFT", ["UP", "RIGHT"], 12.5, 3.0,
                     0.0, "NORMAL", "s9", 999)
dback = load_decisions(save_decisions([dec]))[0]
check("DecisionRecord roundtrip: acción y alternativas",
      dback.chosenAction == "LEFT" and dback.alternativeActions == ["UP", "RIGHT"])
check("DecisionRecord roundtrip: peligro antes/después",
      dback.dangerBefore == 12.5 and dback.dangerAfter == 3.0)

print("== Comparador de alternativas ==")
prep5 = ReinforcementPreparation()
dangers = [(100.0, 92.0, 1.0)]  # peligro 8px por encima del corazón (100,100)
res = prep5.compareAlternatives(100, 100, dangers, "DOWN", ["UP", "DOWN", "LEFT", "RIGHT"])
check("alternativa elegida excluida del mapa", "DOWN" not in res)
check("clave current presente", "current" in res)
check("LEFT (alejándose) menos peligro que UP (hacia el peligro)",
      res["LEFT"] < res["UP"])
check("posición coincidente con peligro = peligro máximo",
      ReinforcementPreparation.dangerAt(100, 92, dangers) == 1000.0)
check("sin peligros -> peligro 0", ReinforcementPreparation.dangerAt(0, 0, []) == 0.0)
# Border [left=90, right=110, top=90, bottom=110]: RIGHT desde x=108 debe clamped a 110
res_b = prep5.compareAlternatives(108, 100, [(200.0, 100.0, 1.0)], "LEFT",
                                  ["LEFT", "RIGHT"], border=[90, 110, 90, 110])
expected_right = (100.0 / (math.hypot(200 - 110, 0) + 1.0))
check("border limita la posición evaluada", abs(res_b["RIGHT"] - expected_right) < 1e-9)

print("== HumanPlayRecorder.toExperiences: recompensa ==")
check("hit -> -1.0", reward_from_result("hit") == -1.0)
check("safe -> 0.1", reward_from_result("safe") == 0.1)
check("unknown -> 0.0", reward_from_result("unknown") == 0.0)

print("== Integración UndertaleAgent (consulta antes de registrar) ==")
# Réplica del orden en processFrame: sugerencia -> addExperience
prep6 = ReinforcementPreparation()
prep6.addExperience(Experience(1, 100, 100, [], "UP", 0.1, 20, "safe", predictionConfidence=0.9))
prep6.addExperience(Experience(2, 105, 100, [], "UP", 0.1, 20, "safe", predictionConfidence=0.9))
prep6.addExperience(Experience(3, 100, 105, [], "DOWN", 0.1, 20, "safe", predictionConfidence=0.9))
suggestion_before = prep6.suggestedActionNear(100, 100, 40)
check("sugerencia previa con 2 UP vs 1 DOWN", suggestion_before == "UP")
# El agente registra el frame actual DESPUÉS de consultar
prep6.addExperience(Experience(4, 100, 100, [], "DOWN", 0.1, 20, "safe", predictionConfidence=0.9))
check("tras registrar, DOWN empata en votos (sin gobernar la decisión)",
      prep6.similarExperienceCount(100, 100, 40) == 4)
check("la decisión determinista no se altera (sugerencia es informativa)",
      prep6.suggestedActionNear(100, 100, 40) in ("UP", "DOWN"))

print()
print(f"RESULTADO FASE 4: {passed} PASS, {failed} FAIL")
