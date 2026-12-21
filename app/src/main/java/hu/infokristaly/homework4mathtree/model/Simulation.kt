package hu.infokristaly.homework4mathtree.model

import hu.infokristaly.homework4mathtree.parser.MathExpressionParser
import java.util.UUID

/**
 * Osztály Definíció (ClassDef) adatmodell:
 * Mezők neve és típusa (pl. "szín" -> "StringNode", "almák" -> "Alma").
 */
data class ClassDef(
    val name: String,                            // Osztály neve (pl. "Alma", "Almafa")
    val properties: Map<String, String> = emptyMap() // Mezőnév -> Típusnév
) : java.io.Serializable {

    fun toJsonString(): String = SimulationJsonSerializer.classDefToJson(this)

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any?>): ClassDef {
            val name = map["name"]?.toString() ?: "ClassDef"
            val props = mutableMapOf<String, String>()
            (map["properties"] as? Map<String, Any?>)?.forEach { (k, v) ->
                props[k] = v?.toString() ?: "StringNode"
            }
            return ClassDef(name, props.toMap())
        }
    }
}

/**
 * Objektum Példány (ObjectInstance) adatmodell:
 * Egy ClassDef alapján létrejött példány a mezők konkrét gépelt értékeivel.
 * Rendelkezik egyedi azonosítóval (id), mint a Java objektum-referenciák.
 */
data class ObjectInstance(
    val name: String,                            // Objektum neve (pl. "zöldAlma", "zöldAlmafa", "kosar")
    val className: String,                       // Az Osztály (ClassDef) neve (pl. "Alma", "ArrayList")
    val properties: Map<String, Any> = emptyMap(), // Mezőnév -> Típusos Érték
    val items: List<Value> = emptyList(),        // Lista típusú objektumok elemei
    val id: String = UUID.randomUUID().toString(), // Egyedi azonosító (mint a Java objektum-referenciák)
    val refCount: Int = 1                        // Hivatkozók száma (reference count)
) : java.io.Serializable {

    fun toJsonString(): String = SimulationJsonSerializer.objectInstanceToJson(this)

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any?>): ObjectInstance {
            val id = map["id"]?.toString() ?: UUID.randomUUID().toString()
            val name = map["name"]?.toString() ?: "Object"
            val className = map["className"]?.toString() ?: "ClassDef"
            val refCount = (map["refCount"] as? Number)?.toInt() ?: 1
            val props = mutableMapOf<String, Any>()
            (map["properties"] as? Map<String, Any?>)?.forEach { (k, v) ->
                if (v is Map<*, *>) {
                    val subObjMap = v as Map<String, Any?>
                    val typeStr = subObjMap["type"]?.toString()
                    val idStr = subObjMap["id"]?.toString()
                    if (typeStr == "ObjectRefNode" && !idStr.isNullOrEmpty()) {
                        props[k] = Value.ObjectRefNode(idStr)
                    } else if (subObjMap.containsKey("className") && subObjMap.containsKey("properties")) {
                        props[k] = fromMap(subObjMap)
                    } else if (!idStr.isNullOrEmpty() && subObjMap.size == 1) {
                        props[k] = Value.ObjectRefNode(idStr)
                    } else {
                        props[k] = v
                    }
                } else {
                    props[k] = v ?: ""
                }
            }
            val itemsList = mutableListOf<Value>()
            (map["items"] as? List<*>)?.forEach { itemAny ->
                if (itemAny != null) {
                    when (itemAny) {
                        is Map<*, *> -> {
                            val idStr = itemAny["id"]?.toString()
                            if (!idStr.isNullOrEmpty()) {
                                itemsList.add(Value.ObjectRefNode(idStr))
                            } else {
                                itemsList.add(parseVariableValue(itemAny.toString()))
                            }
                        }
                        else -> {
                            itemsList.add(parseVariableValue(itemAny.toString()))
                        }
                    }
                }
            }
            return ObjectInstance(name = name, className = className, properties = props.toMap(), items = itemsList.toList(), id = id, refCount = refCount)
        }
    }
}

// Delegation functions for backward compatibility with existing codebase
fun createTypedPropertyValue(propType: String, inputStr: String): Any =
    ObjectPropertyResolver.createTypedPropertyValue(propType, inputStr)

fun parseVariableValue(inputStr: String): Value =
    ObjectPropertyResolver.parseVariableValue(inputStr)

fun updateLocalNestedObject(
    props: Map<String, Any>,
    pathSegments: List<String>,
    createdSubObj: ObjectInstance
): Map<String, Any> = ObjectPropertyResolver.updateLocalNestedObject(props, pathSegments, createdSubObj)

fun updateLocalNestedPropertyValue(
    props: Map<String, Any>,
    pathSegments: List<String>,
    newValue: Any
): Map<String, Any> = ObjectPropertyResolver.updateLocalNestedPropertyValue(props, pathSegments, newValue)

fun getPropertyValueAsString(propValue: Any?): String =
    ObjectPropertyResolver.getPropertyValueAsString(propValue)

fun getPropertyValueAsValue(propValue: Any?): Value =
    ObjectPropertyResolver.getPropertyValueAsValue(propValue)

fun findObjectInstanceByPath(
    path: String,
    currentWorkspace: Workspace,
    simulation: Simulation? = null
): ObjectInstance? = ObjectPropertyResolver.findObjectInstanceByPath(path, currentWorkspace, simulation)

/**
 * Eltávolítja a nem kívánt kulcsszó-előtagokat ("conclude that", "conclude", "set", "property", "variable") a célváltozó nevéről.
 */
fun cleanTargetVariable(rawTarget: String): String {
    var trimmed = rawTarget.trim()
    var lower = trimmed.lowercase()

    if (lower.startsWith("conclude that ")) {
        trimmed = trimmed.substring(14).trim()
        lower = trimmed.lowercase()
    } else if (lower.startsWith("conclude that")) {
        trimmed = trimmed.substring(13).trim()
        lower = trimmed.lowercase()
    } else if (lower.startsWith("conclude ")) {
        trimmed = trimmed.substring(9).trim()
        lower = trimmed.lowercase()
    } else if (lower.startsWith("conclude")) {
        trimmed = trimmed.substring(8).trim()
        lower = trimmed.lowercase()
    }

    if (lower.startsWith("set ")) {
        trimmed = trimmed.substring(4).trim()
        lower = trimmed.lowercase()
    }

    if (lower.startsWith("property ")) {
        trimmed = trimmed.substring(9).trim()
        lower = trimmed.lowercase()
    } else if (lower.startsWith("variable ")) {
        trimmed = trimmed.substring(9).trim()
        lower = trimmed.lowercase()
    }

    return trimmed
}

/**
 * Megnevezett Időzítő (Timer) osztály.
 */
data class Timer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,                            // Időzítő neve (pl. "Klíma Időzítő")
    val targetLabel: String,                     // Cél szabály címke (pl. "Klíma")
    val intervalMillis: Long = 2000L,            // Időköz milliszekundumban
    val isRunning: Boolean = false               // Aktív-e az időzítő
) : java.io.Serializable {

    fun toJsonString(): String = SimulationJsonSerializer.timerToJson(this)

    companion object {
        fun fromMap(map: Map<String, Any?>): Timer {
            return Timer(
                id = map["id"]?.toString() ?: UUID.randomUUID().toString(),
                name = map["name"]?.toString() ?: "Időzítő",
                targetLabel = map["targetLabel"]?.toString() ?: "Klíma",
                intervalMillis = (map["intervalMillis"] as? Number)?.toLong() ?: 2000L,
                isRunning = map["isRunning"] as? Boolean ?: false
            )
        }
    }
}

/**
 * Egy szabály akciója (következménye).
 */
sealed class RuleAction : java.io.Serializable {
    data class Assignment(val targetVariable: String, val valueExpression: String) : RuleAction()
    data class Focus(val focusLabel: String) : RuleAction()
    data class TimerAction(val action: String, val timerName: String) : RuleAction()
    data class CreateObject(val className: String, val target: String) : RuleAction()
    data class DeleteObject(val target: String) : RuleAction()
    data class ListAdd(val listName: String, val valueExpression: String) : RuleAction()
    data class ListInsert(val listName: String, val indexExpression: String, val valueExpression: String) : RuleAction()
    data class ListRemove(val listName: String, val valueExpression: String) : RuleAction()
    data class ListRemoveAt(val listName: String, val indexExpression: String) : RuleAction()
    data class ListSet(val listName: String, val indexExpression: String, val valueExpression: String, val propertyPath: String? = null) : RuleAction()
    data class ListClear(val listName: String) : RuleAction()
    data class ShowToast(val messageExpression: String) : RuleAction()

    fun toActionText(): String {
        return when (this) {
            is Assignment -> "conclude that $targetVariable = $valueExpression"
            is Focus -> "invoke $focusLabel rules"
            is TimerAction -> "$action timer $timerName"
            is CreateObject -> "create object from $className into ${if (target.contains(".")) "property $target" else "variable $target"}"
            is DeleteObject -> "delete object $target"
            is ListAdd -> "add $valueExpression to $listName"
            is ListInsert -> "insert $valueExpression into $listName at $indexExpression"
            is ListRemove -> "remove $valueExpression from $listName"
            is ListRemoveAt -> "remove at $indexExpression from $listName"
            is ListSet -> if (propertyPath != null) "set $listName[$indexExpression].$propertyPath = $valueExpression" else "set $listName[$indexExpression] = $valueExpression"
            is ListClear -> "clear $listName"
            is ShowToast -> "make a toaster message $messageExpression"
        }
    }
}

/**
 * Szabály (Rule) adatmodell.
 */
data class Rule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val label: String = "Alapértelmezett",
    val conditionExpression: String,
    val actions: List<RuleAction> = emptyList(),
    val isUnconditional: Boolean = false,
    val mayCauseChaining: Boolean = true,
    val referencedVariables: List<String> = emptyList(),
    val isActive: Boolean = true
) : java.io.Serializable {

    val targetVariable: String get() = (actions.firstOrNull { it is RuleAction.Assignment } as? RuleAction.Assignment)?.targetVariable ?: ""
    val valueExpression: String get() = (actions.firstOrNull { it is RuleAction.Assignment } as? RuleAction.Assignment)?.valueExpression ?: ""
    val focusLabel: String? get() = (actions.firstOrNull { it is RuleAction.Focus } as? RuleAction.Focus)?.focusLabel
    val timerAction: String? get() = (actions.firstOrNull { it is RuleAction.TimerAction } as? RuleAction.TimerAction)?.action
    val timerName: String? get() = (actions.firstOrNull { it is RuleAction.TimerAction } as? RuleAction.TimerAction)?.timerName
    val createObjectClass: String? get() = (actions.firstOrNull { it is RuleAction.CreateObject } as? RuleAction.CreateObject)?.className
    val createObjectTarget: String? get() = (actions.firstOrNull { it is RuleAction.CreateObject } as? RuleAction.CreateObject)?.target
    val deleteObjectTarget: String? get() = (actions.firstOrNull { it is RuleAction.DeleteObject } as? RuleAction.DeleteObject)?.target

    val isFocusRule: Boolean get() = actions.any { it is RuleAction.Focus }
    val isTimerActionRule: Boolean get() = actions.any { it is RuleAction.TimerAction }
    val isCreateObjectRule: Boolean get() = actions.any { it is RuleAction.CreateObject }
    val isDeleteObjectRule: Boolean get() = actions.any { it is RuleAction.DeleteObject }

    fun toRuleText(): String {
        val actionsStr = if (actions.isEmpty()) {
            "conclude that $targetVariable = $valueExpression"
        } else {
            actions.joinToString(" then ") { it.toActionText() }
        }
        return if (isUnconditional) {
            "unconditionally $actionsStr"
        } else {
            "if $conditionExpression then $actionsStr"
        }
    }

    fun toJsonString(): String = SimulationJsonSerializer.ruleToJson(this)

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any?>): Rule {
            val cond = map["conditionExpression"]?.toString() ?: "true"

            val actionsList = mutableListOf<RuleAction>()
            val rawActions = map["actions"] as? List<Map<String, Any?>>
            if (rawActions != null) {
                for (aMap in rawActions) {
                    val act = parseRuleActionFromMap(aMap)
                    if (act != null) actionsList.add(act)
                }
            }

            if (actionsList.isEmpty()) {
                val tVar = map["targetVariable"]?.toString() ?: ""
                val vExpr = map["valueExpression"]?.toString() ?: ""
                val fLabel = map["focusLabel"]?.toString()
                val tAction = map["timerAction"]?.toString()
                val tName = map["timerName"]?.toString()
                val cClass = map["createObjectClass"]?.toString()
                val cTarget = map["createObjectTarget"]?.toString()

                if (!cClass.isNullOrEmpty() && !cTarget.isNullOrEmpty()) {
                    actionsList.add(RuleAction.CreateObject(cClass, cleanTargetVariable(cTarget)))
                } else if (!tAction.isNullOrEmpty() && !tName.isNullOrEmpty()) {
                    actionsList.add(RuleAction.TimerAction(tAction, tName))
                } else if (!fLabel.isNullOrEmpty()) {
                    actionsList.add(RuleAction.Focus(fLabel))
                } else if (tVar.isNotEmpty()) {
                    actionsList.add(RuleAction.Assignment(cleanTargetVariable(tVar), vExpr))
                }
            }

            val extractedCondVars = extractVariablesFromCondition(cond, null)

            return Rule(
                id = map["id"]?.toString() ?: UUID.randomUUID().toString(),
                name = map["name"]?.toString() ?: "Szabály",
                label = map["label"]?.toString() ?: "Alapértelmezett",
                conditionExpression = cond,
                actions = actionsList.toList(),
                isUnconditional = map["isUnconditional"] as? Boolean ?: false,
                mayCauseChaining = map["mayCauseChaining"] as? Boolean ?: true,
                referencedVariables = extractedCondVars,
                isActive = map["isActive"] as? Boolean ?: true
            )
        }
    }
}

private fun parseRuleActionFromMap(map: Map<String, Any?>): RuleAction? {
    val type = map["type"]?.toString() ?: return null
    return when (type) {
        "Assignment" -> {
            val tVar = map["targetVariable"]?.toString() ?: ""
            val vExpr = map["valueExpression"]?.toString() ?: ""
            RuleAction.Assignment(cleanTargetVariable(tVar), vExpr)
        }
        "Focus" -> {
            val fLabel = map["focusLabel"]?.toString() ?: ""
            RuleAction.Focus(fLabel)
        }
        "TimerAction" -> {
            val act = map["action"]?.toString() ?: "start"
            val tName = map["timerName"]?.toString() ?: ""
            RuleAction.TimerAction(act, tName)
        }
        "CreateObject" -> {
            val cName = map["className"]?.toString() ?: ""
            val target = map["target"]?.toString() ?: ""
            RuleAction.CreateObject(cName, cleanTargetVariable(target))
        }
        "DeleteObject" -> {
            val target = map["target"]?.toString() ?: ""
            RuleAction.DeleteObject(cleanTargetVariable(target))
        }
        "ListAdd" -> {
            val lName = map["listName"]?.toString() ?: ""
            val vExpr = map["valueExpression"]?.toString() ?: ""
            RuleAction.ListAdd(cleanTargetVariable(lName), vExpr)
        }
        "ListInsert" -> {
            val lName = map["listName"]?.toString() ?: ""
            val idxExpr = map["indexExpression"]?.toString() ?: "0"
            val vExpr = map["valueExpression"]?.toString() ?: ""
            RuleAction.ListInsert(cleanTargetVariable(lName), idxExpr, vExpr)
        }
        "ListRemove" -> {
            val lName = map["listName"]?.toString() ?: ""
            val vExpr = map["valueExpression"]?.toString() ?: ""
            RuleAction.ListRemove(cleanTargetVariable(lName), vExpr)
        }
        "ListRemoveAt" -> {
            val lName = map["listName"]?.toString() ?: ""
            val idxExpr = map["indexExpression"]?.toString() ?: "0"
            RuleAction.ListRemoveAt(cleanTargetVariable(lName), idxExpr)
        }
        "ListSet" -> {
            val lName = map["listName"]?.toString() ?: ""
            val idxExpr = map["indexExpression"]?.toString() ?: "0"
            val vExpr = map["valueExpression"]?.toString() ?: ""
            val pPath = map["propertyPath"]?.toString()
            RuleAction.ListSet(cleanTargetVariable(lName), idxExpr, vExpr, pPath)
        }
        "ListClear" -> {
            val lName = map["listName"]?.toString() ?: ""
            RuleAction.ListClear(cleanTargetVariable(lName))
        }
        "ShowToast", "ToasterMessage", "MakeToast" -> {
            val msgExpr = map["messageExpression"]?.toString() ?: map["text"]?.toString() ?: ""
            RuleAction.ShowToast(msgExpr)
        }
        else -> null
    }
}

/**
 * Kinyeri egy szabály feltételében (condition) hivatkozott összes változó, objektum és tulajdonság nevét.
 * A következmény (actions) részben szereplő elemek szándékosan NEM kerülnek bele,
 * így a szabály kizárólag a feltételében szereplő elemek változásakor értékelődik ki.
 */
fun extractVariablesFromCondition(
    condition: String,
    simulation: Simulation? = null
): List<String> {
    if (condition.isEmpty() || condition.equals("true", ignoreCase = true)) {
        return emptyList()
    }
    val parser = MathExpressionParser()
    return parser.extractVariables(condition, simulation = simulation)
        .map { cleanTargetVariable(it) }
        .distinct()
}

/** Delegáló függvény a visszamenőleges kompatibilitás érdekében */
fun extractVariablesFromConditionAndActions(
    condition: String,
    actions: List<RuleAction>,
    simulation: Simulation? = null
): List<String> = extractVariablesFromCondition(condition, simulation)

/**
 * Szöveges Rule Parser: leképezi a szöveges szabályokat Rule objektummá.
 */
object RuleParser {
    fun parseRuleText(
        name: String,
        text: String,
        defaultLabel: String = "Alapértelmezett",
        mayCauseChaining: Boolean = true,
        id: String = UUID.randomUUID().toString(),
        knownObjects: List<String> = emptyList(),
        knownClasses: List<String> = emptyList(),
        simulation: Simulation? = null
    ): Rule {
        val normalizedText = text.replace("“", "\"").replace("”", "\"").replace("‘", "'").replace("’", "'").trim()
        val lower = normalizedText.lowercase()

        val isUnconditional = lower.startsWith("unconditionally")
        val (condition, actionsText) = if (isUnconditional) {
            val rest = normalizedText.substring(15).trim()
            Pair("true", rest)
        } else {
            val ifIndex = lower.indexOf("if")
            if (ifIndex == -1) {
                throw IllegalArgumentException("A szabálynak 'if...then...', 'if...invoke...', 'if...start/stop timer' vagy 'unconditionally...' formátumúnak kell lennie!")
            }

            val thenIndex = lower.indexOf("then", ifIndex + 2)
            if (thenIndex == -1) {
                throw IllegalArgumentException("A szabálynak tartalmaznia kell a 'then' kulcsszót az 'if' feltétel után!")
            }

            val cond = normalizedText.substring(ifIndex + 2, thenIndex).trim()
            if (cond.isEmpty()) {
                throw IllegalArgumentException("Az 'if' és 'then' közötti feltétel nem lehet üres!")
            }
            val rest = normalizedText.substring(thenIndex + 4).trim()
            Pair(cond, rest)
        }

        val clauseStrings = splitActionsByThen(actionsText)
        if (clauseStrings.isEmpty()) {
            throw IllegalArgumentException("A szabálynak tartalmaznia kell legalább egy akciót a 'then' vagy 'unconditionally' után!")
        }

        val parsedActions = clauseStrings.map { parseSingleActionClause(it) }
        val refVars = extractVariablesFromCondition(condition, simulation)

        return Rule(
            id = id,
            name = name,
            label = defaultLabel,
            conditionExpression = condition,
            actions = parsedActions,
            isUnconditional = isUnconditional,
            mayCauseChaining = mayCauseChaining,
            referencedVariables = refVars
        )
    }

    private fun splitActionsByThen(text: String): List<String> {
        val clauses = mutableListOf<String>()
        val sb = StringBuilder()
        var inDoubleQuote = false
        var inSingleQuote = false
        var i = 0

        while (i < text.length) {
            val c = text[i]

            if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote
                sb.append(c)
                i++
                continue
            }
            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote
                sb.append(c)
                i++
                continue
            }

            if (!inDoubleQuote && !inSingleQuote) {
                val remaining = text.substring(i)
                val lowerRemaining = remaining.lowercase()
                if (lowerRemaining.startsWith("then ") || lowerRemaining.startsWith("then\n") || lowerRemaining.startsWith("then\t")) {
                    if (sb.trim().isNotEmpty()) {
                        clauses.add(sb.toString().trim())
                        sb.clear()
                    }
                    i += 4 // Skip "then"
                    continue
                }
            }

            sb.append(c)
            i++
        }

        if (sb.trim().isNotEmpty()) {
            clauses.add(sb.toString().trim())
        }

        return clauses
    }

    private fun parseSingleActionClause(clauseText: String): RuleAction {
        var rest = clauseText.trim()
        if (rest.lowercase().startsWith("then ")) {
            rest = rest.substring(5).trim()
        }
        val lower = rest.lowercase()

        if (lower.startsWith("make a toaster message") || lower.startsWith("make toaster message")) {
            val prefixLen = if (lower.startsWith("make a toaster message")) 22 else 20
            val msgExpr = rest.substring(prefixLen).trim()
            if (msgExpr.isEmpty()) {
                throw IllegalArgumentException("Meg kell adni az üzenetet a 'make a toaster message' után!")
            }
            return RuleAction.ShowToast(msgExpr)
        }

        if (lower.startsWith("invoke") || lower.startsWith("focus on") || lower.startsWith("focuse on")) {
            var labelPart = if (lower.startsWith("invoke")) {
                rest.substring(6).trim()
            } else if (lower.startsWith("focus on")) {
                rest.substring(8).trim()
            } else {
                rest.substring(9).trim()
            }
            if (labelPart.lowercase().endsWith("rules")) {
                labelPart = labelPart.substring(0, labelPart.length - 5).trim()
            }
            if (labelPart.isEmpty()) {
                throw IllegalArgumentException("Meg kell adni a meghívandó címkét! Pl.: invoke Klíma rules")
            }
            return RuleAction.Focus(labelPart)
        }

        if (lower.startsWith("start timer") || lower.startsWith("stop timer") ||
            lower.startsWith("start") || lower.startsWith("stop")
        ) {
            val action = if (lower.contains("start")) "start" else "stop"
            val timerIndex = lower.indexOf("timer")
            val tName = if (timerIndex != -1) {
                rest.substring(timerIndex + 5).trim().removeSurrounding("\"").removeSurrounding("'")
            } else {
                rest.substring(action.length).trim().removeSurrounding("\"").removeSurrounding("'")
            }
            if (tName.isEmpty()) {
                throw IllegalArgumentException("Meg kell adni az időzítő nevét! Pl.: start timer Klíma Időzítő")
            }
            return RuleAction.TimerAction(action, tName)
        }

        if (lower.startsWith("create object") || lower.startsWith("create object from")) {
            var createRest = rest
            if (lower.startsWith("create object from ")) {
                createRest = createRest.substring(19).trim()
            } else if (lower.startsWith("create object ")) {
                createRest = createRest.substring(14).trim()
            }

            val intoIndex = createRest.lowercase().indexOf(" into ")
            if (intoIndex == -1) {
                throw IllegalArgumentException("A 'create object' szabálynak tartalmaznia kell az 'into' kulcsszót! Pl.: create object from Alma into variable alma1")
            }

            val classNamePart = createRest.substring(0, intoIndex).trim()
            var targetPart = createRest.substring(intoIndex + 6).trim()
            val targetLower = targetPart.lowercase()

            if (targetLower.startsWith("variable ")) {
                targetPart = targetPart.substring(9).trim()
            } else if (targetLower.startsWith("property ")) {
                targetPart = targetPart.substring(9).trim()
            }

            if (classNamePart.isEmpty()) {
                throw IllegalArgumentException("Hiányzó Osztály (ClassDef) név a 'create object from' után!")
            }
            if (targetPart.isEmpty()) {
                throw IllegalArgumentException("Hiányzó cél változó vagy tulajdonság név az 'into' után!")
            }

            return RuleAction.CreateObject(classNamePart, cleanTargetVariable(targetPart))
        }

        if (lower.startsWith("create list ") || lower.startsWith("create arraylist ")) {
            val prefixLen = if (lower.startsWith("create list ")) 12 else 17
            val listName = rest.substring(prefixLen).trim()
            if (listName.isEmpty()) {
                throw IllegalArgumentException("Meg kell adni a lista nevét a 'create list' után!")
            }
            return RuleAction.CreateObject("ArrayList", cleanTargetVariable(listName))
        }

        if (lower.startsWith("delete object ") || lower.startsWith("delete ") ||
            lower.startsWith("destroy object ") || lower.startsWith("destroy ") ||
            lower.startsWith("remove object ") || lower.startsWith("töröld az objektumot ") ||
            lower.startsWith("töröld ")
        ) {
            var targetPart = rest
            when {
                lower.startsWith("delete object ") -> targetPart = rest.substring(14).trim()
                lower.startsWith("delete ") -> targetPart = rest.substring(7).trim()
                lower.startsWith("destroy object ") -> targetPart = rest.substring(15).trim()
                lower.startsWith("destroy ") -> targetPart = rest.substring(8).trim()
                lower.startsWith("remove object ") -> targetPart = rest.substring(14).trim()
                lower.startsWith("töröld az objektumot ") -> targetPart = rest.substring(21).trim()
                lower.startsWith("töröld ") -> targetPart = rest.substring(7).trim()
            }
            if (targetPart.lowercase().startsWith("variable ")) {
                targetPart = targetPart.substring(9).trim()
            } else if (targetPart.lowercase().startsWith("property ")) {
                targetPart = targetPart.substring(9).trim()
            }
            if (targetPart.isNotEmpty()) {
                return RuleAction.DeleteObject(cleanTargetVariable(targetPart))
            }
        }

        if (lower.startsWith("add ")) {
            val toIndex = lower.lastIndexOf(" to ")
            if (toIndex != -1 && toIndex > 4) {
                val valExpr = rest.substring(4, toIndex).trim()
                var listPart = rest.substring(toIndex + 4).trim()
                if (listPart.lowercase().startsWith("list ")) {
                    listPart = listPart.substring(5).trim()
                }
                if (valExpr.isNotEmpty() && listPart.isNotEmpty()) {
                    return RuleAction.ListAdd(cleanTargetVariable(listPart), valExpr)
                }
            }
        }

        if (lower.startsWith("insert ")) {
            val intoIndex = lower.indexOf(" into ")
            val atIndex = lower.lastIndexOf(" at ")
            if (intoIndex != -1 && atIndex != -1 && atIndex > intoIndex) {
                val valExpr = rest.substring(7, intoIndex).trim()
                var listPart = rest.substring(intoIndex + 6, atIndex).trim()
                if (listPart.lowercase().startsWith("list ")) {
                    listPart = listPart.substring(5).trim()
                }
                var indexExpr = rest.substring(atIndex + 4).trim()
                if (indexExpr.lowercase().startsWith("index ")) {
                    indexExpr = indexExpr.substring(6).trim()
                }
                if (valExpr.isNotEmpty() && listPart.isNotEmpty() && indexExpr.isNotEmpty()) {
                    return RuleAction.ListInsert(cleanTargetVariable(listPart), indexExpr, valExpr)
                }
            }
        }

        if (lower.startsWith("remove at ")) {
            val fromIndex = lower.indexOf(" from ")
            if (fromIndex != -1) {
                var indexExpr = rest.substring(10, fromIndex).trim()
                if (indexExpr.lowercase().startsWith("index ")) {
                    indexExpr = indexExpr.substring(6).trim()
                }
                var listPart = rest.substring(fromIndex + 6).trim()
                if (listPart.lowercase().startsWith("list ")) {
                    listPart = listPart.substring(5).trim()
                }
                if (indexExpr.isNotEmpty() && listPart.isNotEmpty()) {
                    return RuleAction.ListRemoveAt(cleanTargetVariable(listPart), indexExpr)
                }
            }
        }

        if (lower.startsWith("remove ")) {
            val fromIndex = lower.indexOf(" from ")
            if (fromIndex != -1) {
                val valExpr = rest.substring(7, fromIndex).trim()
                var listPart = rest.substring(fromIndex + 6).trim()
                if (listPart.lowercase().startsWith("list ")) {
                    listPart = listPart.substring(5).trim()
                }
                if (valExpr.isNotEmpty() && listPart.isNotEmpty()) {
                    return RuleAction.ListRemove(cleanTargetVariable(listPart), valExpr)
                }
            }
        }

        if (lower.startsWith("clear ")) {
            var listPart = rest.substring(6).trim()
            if (listPart.lowercase().startsWith("list ")) {
                listPart = listPart.substring(5).trim()
            }
            if (listPart.isNotEmpty()) {
                return RuleAction.ListClear(cleanTargetVariable(listPart))
            }
        }

        if (lower.startsWith("set ")) {
            val eqIndex = rest.indexOf('=')
            if (eqIndex != -1) {
                val targetPart = rest.substring(4, eqIndex).trim()
                val valExpr = rest.substring(eqIndex + 1).trim()
                val bracketOpen = targetPart.indexOf('[')
                val bracketClose = targetPart.indexOf(']', bracketOpen)
                if (bracketOpen != -1 && bracketClose > bracketOpen) {
                    val listName = targetPart.substring(0, bracketOpen).trim()
                    val indexExpr = targetPart.substring(bracketOpen + 1, bracketClose).trim()
                    val afterBracket = targetPart.substring(bracketClose + 1).trim()
                    val propPath = if (afterBracket.startsWith(".")) afterBracket.substring(1).trim() else null
                    if (listName.isNotEmpty() && indexExpr.isNotEmpty() && valExpr.isNotEmpty()) {
                        return RuleAction.ListSet(cleanTargetVariable(listName), indexExpr, valExpr, propPath)
                    }
                }
            }
        }

        var concludePart = rest
        if (lower.startsWith("conclude that ")) {
            concludePart = rest.substring(14).trim()
        } else if (lower.startsWith("conclude that")) {
            concludePart = rest.substring(13).trim()
        } else if (lower.startsWith("conclude ")) {
            concludePart = rest.substring(9).trim()
        } else if (lower.startsWith("conclude")) {
            concludePart = rest.substring(8).trim()
        }

        val eqIndex = concludePart.indexOf('=')
        if (eqIndex == -1) {
            throw IllegalArgumentException("A 'then' utáni akciónál meg kell adni egy érvényes műveletet (értékadás, időzítő vezérlés, fókusz, objektum vagy listakezelés)!")
        }

        val rawTargetVar = concludePart.substring(0, eqIndex).trim()
        val valExpr = concludePart.substring(eqIndex + 1).trim()
        val targetVar = cleanTargetVariable(rawTargetVar)

        if (targetVar.isEmpty()) {
            throw IllegalArgumentException("Hiányzó cél változó név az '=' előtt!")
        }
        if (valExpr.isEmpty()) {
            throw IllegalArgumentException("Hiányzó érték kifejezés az '=' után!")
        }

        val bracketOpen = targetVar.indexOf('[')
        val bracketClose = targetVar.indexOf(']', bracketOpen)
        if (bracketOpen != -1 && bracketClose > bracketOpen) {
            val listName = targetVar.substring(0, bracketOpen).trim()
            val indexExpr = targetVar.substring(bracketOpen + 1, bracketClose).trim()
            val afterBracket = targetVar.substring(bracketClose + 1).trim()
            val propPath = if (afterBracket.startsWith(".")) afterBracket.substring(1).trim() else null
            if (listName.isNotEmpty() && indexExpr.isNotEmpty()) {
                return RuleAction.ListSet(cleanTargetVariable(listName), indexExpr, valExpr, propPath)
            }
        }

        return RuleAction.Assignment(targetVar, valExpr)
    }
}

/**
 * Felhasználó által definiált függvény adatai.
 */
data class UserFunctionData(
    val name: String,
    val parameters: List<String> = emptyList(),
    val expressionBody: String = ""
) : java.io.Serializable

/**
 * Munkaterület (Workspace) adatmodell.
 */
data class Workspace(
    val name: String,
    val variables: Map<String, String> = emptyMap(),
    val variableTypes: Map<String, String> = emptyMap(),
    val functions: List<UserFunctionData> = emptyList(),
    val rules: List<Rule> = emptyList(),
    val timers: List<Timer> = emptyList(),
    val classDefs: Map<String, ClassDef> = emptyMap(),
    val objects: Map<String, ObjectInstance> = emptyMap(),
    val objectRefs: Map<String, ObjectInstance> = emptyMap()
) {
    fun getVariableType(varName: String): String {
        val explicitType = variableTypes[varName]
        if (!explicitType.isNullOrEmpty()) return explicitType

        val targetObj = ObjectPropertyResolver.findObject(varName, this)
        if (targetObj != null) {
            return targetObj.className
        }

        val valStr = variables[varName]?.trim() ?: ""
        if (valStr.lowercase() == "true" || valStr.lowercase() == "false" || valStr.lowercase() == "igaz" || valStr.lowercase() == "hamis") {
            return "BooleanNode"
        }
        if (valStr.toDoubleOrNull() != null) {
            return "NumberNode"
        }
        return "StringNode"
    }

    fun toJsonString(): String = SimulationJsonSerializer.workspaceToJson(this)

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any?>): Workspace {
            val name = map["name"] as? String ?: "Workspace"

            val varsMap = mutableMapOf<String, String>()
            (map["variables"] as? Map<String, Any?>)?.forEach { (k, v) ->
                varsMap[k] = v?.toString() ?: ""
            }

            val funcsList = mutableListOf<UserFunctionData>()
            (map["functions"] as? List<Map<String, Any?>>)?.forEach { fMap ->
                val fName = fMap["name"] as? String ?: ""
                val fBody = fMap["expressionBody"] as? String ?: ""
                val params = (fMap["parameters"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                funcsList.add(UserFunctionData(fName, params, fBody))
            }

            val rulesList = mutableListOf<Rule>()
            (map["rules"] as? List<Map<String, Any?>>)?.forEach { rMap ->
                rulesList.add(Rule.fromMap(rMap))
            }

            val timersList = mutableListOf<Timer>()
            (map["timers"] as? List<Map<String, Any?>>)?.forEach { tMap ->
                timersList.add(Timer.fromMap(tMap))
            }

            val classDefsMap = mutableMapOf<String, ClassDef>()
            (map["classDefs"] as? List<Map<String, Any?>>)?.forEach { cdMap ->
                val cd = ClassDef.fromMap(cdMap)
                classDefsMap[cd.name] = cd
            }

            val objectsMap = mutableMapOf<String, ObjectInstance>()
            (map["objects"] as? List<Map<String, Any?>>)?.forEach { objMap ->
                val obj = ObjectInstance.fromMap(objMap)
                objectsMap[obj.name] = obj
            }

            val varTypesMap = mutableMapOf<String, String>()
            (map["variableTypes"] as? Map<String, Any?>)?.forEach { (k, v) ->
                if (!objectsMap.containsKey(k)) {
                    varTypesMap[k] = v?.toString() ?: "StringNode"
                }
            }

            val objectRefsMap = mutableMapOf<String, ObjectInstance>()
            val rawRefs = map["objectRefs"]
            if (rawRefs is List<*>) {
                rawRefs.forEach { item ->
                    if (item is Map<*, *>) {
                        val obj = ObjectInstance.fromMap(item as Map<String, Any?>)
                        objectRefsMap[obj.id] = obj
                    }
                }
            } else if (rawRefs is Map<*, *>) {
                rawRefs.forEach { (_, v) ->
                    if (v is Map<*, *>) {
                        val obj = ObjectInstance.fromMap(v as Map<String, Any?>)
                        objectRefsMap[obj.id] = obj
                    }
                }
            }

            val embeddedIds = mutableSetOf<String>()
            fun collectEmbeddedIds(obj: ObjectInstance) {
                obj.properties.values.forEach { propVal ->
                    if (propVal is ObjectInstance) {
                        embeddedIds.add(propVal.id)
                        collectEmbeddedIds(propVal)
                    }
                }
            }

            if (objectRefsMap.isEmpty()) {
                objectsMap.values.forEach { objectRefsMap[it.id] = it }
            }

            objectsMap.values.forEach { collectEmbeddedIds(it) }
            objectRefsMap.values.forEach { collectEmbeddedIds(it) }

            val cleanedObjectRefs = objectRefsMap.filterKeys { it !in embeddedIds }.toMutableMap()

            fun resolveItemsObjectRefs(obj: ObjectInstance): ObjectInstance {
                if (obj.items.isEmpty()) return obj
                val newItems = obj.items.map { item ->
                    val str = if (item is Value.ObjectRefNode) item.id else item.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                    val refObj = cleanedObjectRefs[str]
                        ?: cleanedObjectRefs.values.find { it.id == str || it.name.equals(str, ignoreCase = true) }
                        ?: objectsMap[str]
                        ?: objectsMap.values.find { it.id == str || it.name.equals(str, ignoreCase = true) }
                    if (refObj != null) {
                        Value.ObjectRefNode(refObj.id)
                    } else {
                        item
                    }
                }
                return obj.copy(items = newItems)
            }

            val finalObjectsMap = mutableMapOf<String, ObjectInstance>()

            objectsMap.forEach { (name, obj) ->
                if (obj.className == "ObjectRefNode") {
                    var targetId = ObjectPropertyResolver.getReferencedObjectId(obj, Workspace(name = name, objectRefs = cleanedObjectRefs))
                    if (!cleanedObjectRefs.containsKey(targetId)) {
                        if (cleanedObjectRefs.containsKey(obj.id)) {
                            targetId = obj.id
                        } else {
                            val matched = cleanedObjectRefs.values.find { it.name.equals(name, ignoreCase = true) }
                            if (matched != null) {
                                targetId = matched.id
                            }
                        }
                    }
                    if (!cleanedObjectRefs.containsKey(targetId)) {
                        val isListInRules = rulesList.any { rule ->
                            rule.actions.any { act ->
                                (act is RuleAction.ListAdd && (act.listName.equals(name, ignoreCase = true) || act.listName.startsWith("$name."))) ||
                                (act is RuleAction.ListInsert && (act.listName.equals(name, ignoreCase = true) || act.listName.startsWith("$name."))) ||
                                (act is RuleAction.ListRemove && (act.listName.equals(name, ignoreCase = true) || act.listName.startsWith("$name."))) ||
                                (act is RuleAction.ListRemoveAt && (act.listName.equals(name, ignoreCase = true) || act.listName.startsWith("$name."))) ||
                                (act is RuleAction.ListSet && (act.listName.equals(name, ignoreCase = true) || act.listName.startsWith("$name."))) ||
                                (act is RuleAction.ListClear && (act.listName.equals(name, ignoreCase = true) || act.listName.startsWith("$name.")))
                            }
                        }
                        val createObjClassName = rulesList.mapNotNull { r ->
                            r.actions.filterIsInstance<RuleAction.CreateObject>().find { it.target.equals(name, ignoreCase = true) }?.className
                        }.firstOrNull()

                        val className = (map["variableTypes"] as? Map<*, *>)?.get(name)?.toString()
                            ?: createObjClassName
                            ?: classDefsMap.keys.find { it.equals(name, ignoreCase = true) }
                            ?: classDefsMap.keys.find { name.lowercase().startsWith(it.lowercase()) || it.lowercase().startsWith(name.lowercase()) }
                            ?: classDefsMap.values.find { cDef ->
                                cDef.properties.keys.any { pName ->
                                    rulesList.any { r -> r.toRuleText().lowercase().contains("$name.$pName".lowercase()) }
                                }
                            }?.name
                            ?: if (isListInRules) "ArrayList" else null

                        if (className != null) {
                            val cDef = classDefsMap[className]
                            val subProps = mutableMapOf<String, Any>()
                            cDef?.properties?.forEach { (pName, pType) ->
                                subProps[pName] = ObjectPropertyResolver.createTypedPropertyValue(pType, "")
                            }
                            val newInst = ObjectInstance(
                                id = targetId,
                                name = name,
                                className = className,
                                properties = subProps.toMap()
                            )
                            cleanedObjectRefs[targetId] = newInst
                        }
                    }
                    finalObjectsMap[name] = ObjectPropertyResolver.createObjectRefNode(name, targetId, obj.id)
                } else {
                    if (!cleanedObjectRefs.containsKey(obj.id)) {
                        cleanedObjectRefs[obj.id] = obj
                    }
                    finalObjectsMap[name] = ObjectPropertyResolver.createObjectRefNode(name, obj.id, obj.id)
                }
            }

            val uuidRegex = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
            val sanitizedObjectsMap = finalObjectsMap.filterKeys { key -> !uuidRegex.matches(key) }
            val finalObjectRefsMap = cleanedObjectRefs.mapValues { (_, obj) -> resolveItemsObjectRefs(obj) }

            return Workspace(name, varsMap.toMap(), varTypesMap.toMap(), funcsList.toList(), rulesList.toList(), timersList.toList(), classDefsMap.toMap(), sanitizedObjectsMap.toMap(), finalObjectRefsMap.toMap())
        }
    }
}

/**
 * Szimuláció adatmodell.
 */
data class Simulation(
    val activeWorkspaceName: String = "Fő_Munkaterület",
    val workspaces: Map<String, Workspace> = mapOf(
        "Fő_Munkaterület" to Workspace(
            name = "Fő_Munkaterület",
            variables = mapOf("v1" to "teszt", "a" to "1", "b" to "3", "temp" to "28", "isHot" to "true", "x1" to "2"),
            variableTypes = mapOf("v1" to "StringNode", "a" to "NumberNode", "b" to "NumberNode", "temp" to "NumberNode", "isHot" to "BooleanNode", "x1" to "NumberNode"),
            functions = listOf(
                UserFunctionData("függvény1", listOf("x"), "2 * x")
            ),
            rules = listOf(
                Rule(
                    name = "Init Szabály - x1 kezdőérték",
                    label = "init",
                    conditionExpression = "true",
                    actions = listOf(RuleAction.Assignment("x1", "2")),
                    isUnconditional = true
                ),
                Rule(
                    name = "Chaining Szabály - x1 növelése",
                    label = "Teszt",
                    conditionExpression = "x1 <= 10",
                    actions = listOf(RuleAction.Assignment("x1", "x1 + 2")),
                    mayCauseChaining = true,
                    referencedVariables = listOf("x1")
                ),
                Rule(
                    name = "Kánikula Fókusz",
                    label = "init",
                    conditionExpression = "isHot == true",
                    actions = listOf(RuleAction.Focus("Klíma")),
                    referencedVariables = listOf("isHot")
                ),
                Rule(
                    name = "Klíma Időzítő Indítása",
                    label = "Klíma",
                    conditionExpression = "temp > 25",
                    actions = listOf(RuleAction.TimerAction("start", "Klíma Időzítő")),
                    referencedVariables = listOf("temp")
                ),
                Rule(
                    name = "Klíma Időzítő Leállítása",
                    label = "Klíma",
                    conditionExpression = "temp <= 20",
                    actions = listOf(RuleAction.TimerAction("stop", "Klíma Időzítő")),
                    referencedVariables = listOf("temp")
                ),
                Rule(
                    name = "Hőmérséklet Riasztás",
                    label = "Klíma",
                    conditionExpression = "temp > 25",
                    actions = listOf(RuleAction.Assignment("status", "\"Hűtés_szükséges\"")),
                    referencedVariables = listOf("temp")
                )
            ),
            timers = listOf(
                Timer(
                    name = "Klíma Időzítő",
                    targetLabel = "Klíma",
                    intervalMillis = 2000L,
                    isRunning = false
                )
            ),
            classDefs = mapOf(
                "ArrayList" to ClassDef(
                    name = "ArrayList",
                    properties = mapOf("size" to "NumberNode", "isEmpty" to "BooleanNode")
                ),
                "Alma" to ClassDef(
                    name = "Alma",
                    properties = mapOf("szín" to "StringNode", "súly" to "NumberNode")
                ),
                "Almafa" to ClassDef(
                    name = "Almafa",
                    properties = mapOf("csemete" to "Almafa", "almák" to "Alma")
                )
            ),
            objects = mapOf(
                "zöldAlmafa" to ObjectInstance(
                    name = "zöldAlmafa",
                    className = "Almafa",
                    properties = mapOf(
                        "almák" to ObjectInstance(
                            name = "zöldAlmafa_almák",
                            className = "Alma",
                            properties = mapOf("szín" to StringNode("zöld"), "súly" to NumberNode(150.0))
                        )
                    )
                )
            )
        ),
        "Fizika" to Workspace(
            name = "Fizika",
            variables = mapOf("g" to "9.81", "m" to "5"),
            variableTypes = mapOf("g" to "NumberNode", "m" to "NumberNode"),
            functions = listOf(
                UserFunctionData("f1", listOf("x"), "3 * x"),
                UserFunctionData("f2", listOf("b"), "b ^ 2")
            ),
            rules = listOf(
                Rule(
                    name = "Erő számítás",
                    label = "Fizika",
                    conditionExpression = "m > 0",
                    actions = listOf(RuleAction.Assignment("F", "m * g")),
                    referencedVariables = listOf("m")
                )
            )
        )
    )
) {
    fun getActiveWorkspace(): Workspace {
        return workspaces[activeWorkspaceName] ?: workspaces.values.firstOrNull() ?: Workspace("Fő_Munkaterület")
    }

    fun toJsonString(): String = SimulationJsonSerializer.simulationToJson(this)

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromJsonString(jsonString: String): Simulation {
            val parsed = SimulationJsonSerializer.parseJson(jsonString) as? Map<String, Any?>
                ?: throw IllegalArgumentException("Érvénytelen JSON tartalom!")

            val activeName = parsed["activeWorkspaceName"] as? String ?: "Fő_Munkaterület"
            val wsList = parsed["workspaces"] as? List<Map<String, Any?>> ?: emptyList()

            val wsMap = mutableMapOf<String, Workspace>()
            wsList.forEach { wsMapData ->
                val ws = Workspace.fromMap(wsMapData)
                wsMap[ws.name] = ws
            }

            if (wsMap.isEmpty()) {
                val defaultWs = Workspace("Fő_Munkaterület")
                wsMap[defaultWs.name] = defaultWs
            }

            val finalActiveName = if (wsMap.containsKey(activeName)) activeName else wsMap.keys.first()

            return Simulation(activeWorkspaceName = finalActiveName, workspaces = wsMap.toMap())
        }
    }
}
