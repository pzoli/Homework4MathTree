package hu.infokristaly.homework4mathtree.model

/**
 * Szolgáltatás a szimulációs adatmodellek JSON szerializációjára és deszerializációjára.
 * Támogatja a formázott (pretty-printed) JSON kimenetet a könnyű olvashatóságért és mentésért.
 * Egyetlen felelősségi kör (SRP): elszigeteli a JSON formázást és értelmezést a tartományi adatmodellektől.
 */
object SimulationJsonSerializer {

    fun escapeJson(str: String): String = str
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")

    private fun indent(depth: Int): String = "  ".repeat(depth)

    fun classDefToJson(classDef: ClassDef, depth: Int = 0): String {
        val i0 = indent(depth)
        val i1 = indent(depth + 1)
        val propsEntries = classDef.properties.toMap().entries
        if (propsEntries.isEmpty()) {
            return "$i0{\n$i1\"name\": \"${escapeJson(classDef.name)}\",\n$i1\"properties\": {}\n$i0}"
        }
        val propsStr = propsEntries.joinToString(",\n") { (k, v) ->
            "${indent(depth + 2)}\"${escapeJson(k)}\": \"${escapeJson(v)}\""
        }
        return "$i0{\n$i1\"name\": \"${escapeJson(classDef.name)}\",\n$i1\"properties\": {\n$propsStr\n$i1}\n$i0}"
    }

    fun objectInstanceToJson(obj: ObjectInstance, depth: Int = 0): String {
        val i0 = indent(depth)
        val i1 = indent(depth + 1)
        val i2 = indent(depth + 2)

        val propsEntries = obj.properties.toMap().entries
        val propsStr = if (propsEntries.isEmpty()) "{}" else {
            "{\n" + propsEntries.joinToString(",\n") { (k, v) ->
                val valStr = when (v) {
                    is ObjectInstance -> objectInstanceToJson(v, depth + 2).trimStart()
                    is ExpressionNode -> "\"${escapeJson(v.getValue().toDisplayString())}\""
                    is Value -> when (v) {
                        is Value.ObjectRefNode -> "{ \"type\": \"ObjectRefNode\", \"id\": \"${escapeJson(v.id)}\" }"
                        else -> "\"${escapeJson(v.toDisplayString())}\""
                    }
                    else -> "\"${escapeJson(v.toString())}\""
                }
                "$i2\"${escapeJson(k)}\": $valStr"
            } + "\n$i1}"
        }

        val itemsStr = if (obj.items.isEmpty()) "[]" else {
            "[\n" + obj.items.joinToString(",\n") { item ->
                val itemJson = when (item) {
                    is Value.ObjectRefNode -> "{ \"type\": \"ObjectRefNode\", \"id\": \"${escapeJson(item.id)}\" }"
                    else -> "\"${escapeJson(item.toDisplayString())}\""
                }
                "$i2$itemJson"
            } + "\n$i1]"
        }

        return "$i0{\n$i1\"id\": \"${escapeJson(obj.id)}\",\n$i1\"name\": \"${escapeJson(obj.name)}\",\n$i1\"className\": \"${escapeJson(obj.className)}\",\n$i1\"refCount\": ${obj.refCount},\n$i1\"properties\": $propsStr,\n$i1\"items\": $itemsStr\n$i0}"
    }

    fun timerToJson(timer: Timer, depth: Int = 0): String {
        val i0 = indent(depth)
        val i1 = indent(depth + 1)
        return "$i0{\n" +
            "$i1\"id\": \"${escapeJson(timer.id)}\",\n" +
            "$i1\"name\": \"${escapeJson(timer.name)}\",\n" +
            "$i1\"targetLabel\": \"${escapeJson(timer.targetLabel)}\",\n" +
            "$i1\"intervalMillis\": ${timer.intervalMillis},\n" +
            "$i1\"isRunning\": ${timer.isRunning}\n" +
            "$i0}"
    }

    fun ruleActionToJson(action: RuleAction, depth: Int = 0): String {
        val i0 = indent(depth)
        val i1 = indent(depth + 1)
        return when (action) {
            is RuleAction.Assignment -> "$i0{\n$i1\"type\": \"Assignment\",\n$i1\"targetVariable\": \"${escapeJson(action.targetVariable)}\",\n$i1\"valueExpression\": \"${escapeJson(action.valueExpression)}\"\n$i0}"
            is RuleAction.Focus -> "$i0{\n$i1\"type\": \"Focus\",\n$i1\"focusLabel\": \"${escapeJson(action.focusLabel)}\"\n$i0}"
            is RuleAction.TimerAction -> "$i0{\n$i1\"type\": \"TimerAction\",\n$i1\"action\": \"${escapeJson(action.action)}\",\n$i1\"timerName\": \"${escapeJson(action.timerName)}\"\n$i0}"
            is RuleAction.CreateObject -> "$i0{\n$i1\"type\": \"CreateObject\",\n$i1\"className\": \"${escapeJson(action.className)}\",\n$i1\"target\": \"${escapeJson(action.target)}\"\n$i0}"
            is RuleAction.DeleteObject -> "$i0{\n$i1\"type\": \"DeleteObject\",\n$i1\"target\": \"${escapeJson(action.target)}\"\n$i0}"
            is RuleAction.ListAdd -> "$i0{\n$i1\"type\": \"ListAdd\",\n$i1\"listName\": \"${escapeJson(action.listName)}\",\n$i1\"valueExpression\": \"${escapeJson(action.valueExpression)}\"\n$i0}"
            is RuleAction.ListInsert -> "$i0{\n$i1\"type\": \"ListInsert\",\n$i1\"listName\": \"${escapeJson(action.listName)}\",\n$i1\"indexExpression\": \"${escapeJson(action.indexExpression)}\",\n$i1\"valueExpression\": \"${escapeJson(action.valueExpression)}\"\n$i0}"
            is RuleAction.ListRemove -> "$i0{\n$i1\"type\": \"ListRemove\",\n$i1\"listName\": \"${escapeJson(action.listName)}\",\n$i1\"valueExpression\": \"${escapeJson(action.valueExpression)}\"\n$i0}"
            is RuleAction.ListRemoveAt -> "$i0{\n$i1\"type\": \"ListRemoveAt\",\n$i1\"listName\": \"${escapeJson(action.listName)}\",\n$i1\"indexExpression\": \"${escapeJson(action.indexExpression)}\"\n$i0}"
            is RuleAction.ListSet -> "$i0{\n$i1\"type\": \"ListSet\",\n$i1\"listName\": \"${escapeJson(action.listName)}\",\n$i1\"indexExpression\": \"${escapeJson(action.indexExpression)}\",\n$i1\"valueExpression\": \"${escapeJson(action.valueExpression)}\",\n$i1\"propertyPath\": ${if (action.propertyPath != null) "\"${escapeJson(action.propertyPath)}\"" else "null"}\n$i0}"
            is RuleAction.ListClear -> "$i0{\n$i1\"type\": \"ListClear\",\n$i1\"listName\": \"${escapeJson(action.listName)}\"\n$i0}"
            is RuleAction.ShowToast -> "$i0{\n$i1\"type\": \"ShowToast\",\n$i1\"messageExpression\": \"${escapeJson(action.messageExpression)}\"\n$i0}"
        }
    }

    fun ruleToJson(rule: Rule, depth: Int = 0): String {
        val i0 = indent(depth)
        val i1 = indent(depth + 1)
        val i2 = indent(depth + 2)

        val actionsJson = if (rule.actions.isEmpty()) "[]" else {
            "[\n" + rule.actions.joinToString(",\n") { ruleActionToJson(it, depth + 2) } + "\n$i1]"
        }

        val refVarsStr = if (rule.referencedVariables.isEmpty()) "[]" else {
            "[\n" + rule.referencedVariables.toList().joinToString(",\n") { "$i2\"${escapeJson(it)}\"" } + "\n$i1]"
        }

        return "$i0{\n" +
            "$i1\"id\": \"${escapeJson(rule.id)}\",\n" +
            "$i1\"name\": \"${escapeJson(rule.name)}\",\n" +
            "$i1\"label\": \"${escapeJson(rule.label)}\",\n" +
            "$i1\"conditionExpression\": \"${escapeJson(rule.conditionExpression)}\",\n" +
            "$i1\"targetVariable\": \"${escapeJson(rule.targetVariable)}\",\n" +
            "$i1\"valueExpression\": \"${escapeJson(rule.valueExpression)}\",\n" +
            "$i1\"isUnconditional\": ${rule.isUnconditional},\n" +
            "$i1\"mayCauseChaining\": ${rule.mayCauseChaining},\n" +
            "$i1\"referencedVariables\": $refVarsStr,\n" +
            "$i1\"isActive\": ${rule.isActive},\n" +
            "$i1\"actions\": $actionsJson\n" +
            "$i0}"
    }

    fun workspaceToJson(workspace: Workspace, depth: Int = 0): String {
        val i0 = indent(depth)
        val i1 = indent(depth + 1)
        val i2 = indent(depth + 2)

        val varsEntries = workspace.variables.toMap().entries
        val varsStr = if (varsEntries.isEmpty()) "{}" else {
            "{\n" + varsEntries.joinToString(",\n") { (k, v) ->
                "$i2\"${escapeJson(k)}\": \"${escapeJson(v)}\""
            } + "\n$i1}"
        }

        val varTypesEntries = workspace.variableTypes.toMap().entries.filter { (k, _) ->
            !workspace.objects.containsKey(k) && !workspace.objectRefs.containsKey(k)
        }
        val varTypesStr = if (varTypesEntries.isEmpty()) "{}" else {
            "{\n" + varTypesEntries.joinToString(",\n") { (k, v) ->
                "$i2\"${escapeJson(k)}\": \"${escapeJson(v)}\""
            } + "\n$i1}"
        }

        val funcsStr = if (workspace.functions.isEmpty()) "[]" else {
            "[\n" + workspace.functions.joinToString(",\n") { f ->
                val paramsStr = if (f.parameters.isEmpty()) "[]" else {
                    "[" + f.parameters.joinToString(", ") { "\"${escapeJson(it)}\"" } + "]"
                }
                "$i2{\n${indent(depth + 3)}\"name\": \"${escapeJson(f.name)}\",\n${indent(depth + 3)}\"parameters\": $paramsStr,\n${indent(depth + 3)}\"expressionBody\": \"${escapeJson(f.expressionBody)}\"\n$i2}"
            } + "\n$i1]"
        }

        val rulesStr = if (workspace.rules.isEmpty()) "[]" else {
            "[\n" + workspace.rules.joinToString(",\n") { ruleToJson(it, depth + 2) } + "\n$i1]"
        }

        val timersStr = if (workspace.timers.isEmpty()) "[]" else {
            "[\n" + workspace.timers.joinToString(",\n") { timerToJson(it, depth + 2) } + "\n$i1]"
        }

        val classDefsStr = if (workspace.classDefs.isEmpty()) "[]" else {
            "[\n" + workspace.classDefs.values.joinToString(",\n") { classDefToJson(it, depth + 2) } + "\n$i1]"
        }

        val allRefsMap = workspace.objectRefs.toMutableMap()
        workspace.objects.values.forEach { obj ->
            if (!allRefsMap.containsKey(obj.id) && (obj.properties.isNotEmpty() || obj.items.isNotEmpty())) {
                allRefsMap[obj.id] = obj
            }
        }

        val objectsStr = if (workspace.objects.isEmpty()) "[]" else {
            "[\n" + workspace.objects.values.joinToString(",\n") { obj ->
                val refNode = ObjectInstance(name = obj.name, className = "ObjectRefNode", id = obj.id)
                objectInstanceToJson(refNode, depth + 2)
            } + "\n$i1]"
        }

        val objectRefsStr = if (allRefsMap.isEmpty()) "[]" else {
            "[\n" + allRefsMap.values.joinToString(",\n") { objectInstanceToJson(it, depth + 2) } + "\n$i1]"
        }

        return "$i0{\n" +
            "$i1\"name\": \"${escapeJson(workspace.name)}\",\n" +
            "$i1\"variables\": $varsStr,\n" +
            "$i1\"variableTypes\": $varTypesStr,\n" +
            "$i1\"functions\": $funcsStr,\n" +
            "$i1\"rules\": $rulesStr,\n" +
            "$i1\"timers\": $timersStr,\n" +
            "$i1\"classDefs\": $classDefsStr,\n" +
            "$i1\"objects\": $objectsStr,\n" +
            "$i1\"objectRefs\": $objectRefsStr\n" +
            "$i0}"
    }

    fun simulationToJson(simulation: Simulation, depth: Int = 0): String {
        val i0 = indent(depth)
        val i1 = indent(depth + 1)
        val wsStr = if (simulation.workspaces.isEmpty()) "[]" else {
            "[\n" + simulation.workspaces.values.joinToString(",\n") { workspaceToJson(it, depth + 2) } + "\n$i1]"
        }
        return "$i0{\n" +
            "$i1\"activeWorkspaceName\": \"${escapeJson(simulation.activeWorkspaceName)}\",\n" +
            "$i1\"workspaces\": $wsStr\n" +
            "$i0}"
    }

    fun parseJson(jsonString: String): Any? {
        return SimpleJsonParser(jsonString).parseValue()
    }

    private class SimpleJsonParser(private val json: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= json.length) return null
            return when (val c = json[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                else -> if (c.isDigit() || c == '-') parseNumber() else null
            }
        }

        private fun skipWhitespace() {
            while (pos < json.length && json[pos].isWhitespace()) pos++
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // skip '{'
            val map = mutableMapOf<String, Any?>()
            while (pos < json.length) {
                skipWhitespace()
                if (pos < json.length && json[pos] == '}') {
                    pos++
                    return map
                }
                val key = parseString()
                skipWhitespace()
                if (pos < json.length && json[pos] == ':') pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < json.length && json[pos] == ',') {
                    pos++
                } else if (pos < json.length && json[pos] == '}') {
                    pos++
                    return map
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++ // skip '['
            val list = mutableListOf<Any?>()
            while (pos < json.length) {
                skipWhitespace()
                if (pos < json.length && json[pos] == ']') {
                    pos++
                    return list
                }
                val item = parseValue()
                list.add(item)
                skipWhitespace()
                if (pos < json.length && json[pos] == ',') {
                    pos++
                } else if (pos < json.length && json[pos] == ']') {
                    pos++
                    return list
                }
            }
            return list
        }

        private fun parseString(): String {
            pos++ // skip '"'
            val sb = StringBuilder()
            while (pos < json.length) {
                val c = json[pos]
                if (c == '"') {
                    pos++
                    return sb.toString()
                }
                if (c == '\\' && pos + 1 < json.length) {
                    pos++
                    when (val esc = json[pos]) {
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
                pos++
            }
            return sb.toString()
        }

        private fun parseBoolean(): Boolean {
            if (json.startsWith("true", pos)) {
                pos += 4
                return true
            }
            if (json.startsWith("false", pos)) {
                pos += 5
                return false
            }
            return false
        }

        private fun parseNull(): Any? {
            if (json.startsWith("null", pos)) pos += 4
            return null
        }

        private fun parseNumber(): Number {
            val start = pos
            if (json[pos] == '-') pos++
            while (pos < json.length && (json[pos].isDigit() || json[pos] == '.')) pos++
            val numStr = json.substring(start, pos)
            return numStr.toDoubleOrNull() ?: 0.0
        }
    }
}
