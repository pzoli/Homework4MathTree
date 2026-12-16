package hu.infokristaly.homework4mathtree.model

/**
 * Szolgáltatás az Objektum Példányok (ObjectInstance) és Osztályok (ClassDef)
 * tulajdonság-elérési útvonalainak (pl. zöldAlma.szín vagy Kert.zöldAlmafa.almák.szín)
 * feloldására, frissítésére és típusos átalakítására.
 * Egyetlen felelősségi kör (SRP): kezeli a beágyazott objektumstruktúrák és tulajdonságok életciklusát és műveleteit.
 */
object ObjectPropertyResolver {

    fun createTypedPropertyValue(propType: String, inputStr: String): Any {
        val trimmed = inputStr.trim()
        return when (propType) {
            "NumberNode" -> {
                val num = trimmed.toDoubleOrNull() ?: 0.0
                NumberNode(num)
            }
            "BooleanNode" -> {
                val b = trimmed.lowercase() == "true" || trimmed.lowercase() == "igaz" || trimmed == "1"
                BooleanNode(b)
            }
            "StringNode" -> {
                val str = trimmed.removeSurrounding("\"").removeSurrounding("'")
                StringNode(str)
            }
            "VariableNode" -> {
                VariableNode(trimmed, Value.Text(trimmed))
            }
            else -> {
                StringNode(trimmed.removeSurrounding("\"").removeSurrounding("'"))
            }
        }
    }

    fun parseVariableValue(inputStr: String): Value {
        val trimmed = inputStr.trim()
        if ((trimmed.startsWith("\"") && trimmed.endsWith("\"")) ||
            (trimmed.startsWith("'") && trimmed.endsWith("'"))
        ) {
            return Value.Text(trimmed.substring(1, trimmed.length - 1))
        }
        val num = trimmed.toDoubleOrNull()
        if (num != null) {
            return Value.Number(num)
        }
        if (trimmed.equals("true", ignoreCase = true) || trimmed.equals("igaz", ignoreCase = true)) {
            return Value.Bool(true)
        }
        if (trimmed.equals("false", ignoreCase = true) || trimmed.equals("hamis", ignoreCase = true)) {
            return Value.Bool(false)
        }
        return Value.Text(trimmed)
    }

    fun updateLocalNestedObject(
        props: Map<String, Any>,
        pathSegments: List<String>,
        createdSubObj: ObjectInstance
    ): Map<String, Any> {
        if (pathSegments.isEmpty()) return props
        val head = pathSegments[0]
        if (pathSegments.size == 1) {
            return props + (head to createdSubObj)
        } else {
            val childVal = props[head]
            val childObj: ObjectInstance = when (childVal) {
                is ObjectInstance -> childVal
                else -> ObjectInstance(name = head, className = "ClassDef", properties = emptyMap())
            }
            val updatedChildProps = updateLocalNestedObject(childObj.properties, pathSegments.subList(1, pathSegments.size), createdSubObj)
            val updatedChildObj = childObj.copy(properties = updatedChildProps)
            return props + (head to updatedChildObj)
        }
    }

    fun updateLocalNestedPropertyValue(
        props: Map<String, Any>,
        pathSegments: List<String>,
        newValue: Any
    ): Map<String, Any> {
        if (pathSegments.isEmpty()) return props
        val head = pathSegments[0]
        if (pathSegments.size == 1) {
            return props + (head to newValue)
        } else {
            val childVal = props[head]
            val childObj: ObjectInstance = when (childVal) {
                is ObjectInstance -> childVal
                else -> ObjectInstance(name = head, className = "ClassDef", properties = emptyMap())
            }
            val updatedChildProps = updateLocalNestedPropertyValue(childObj.properties, pathSegments.subList(1, pathSegments.size), newValue)
            val updatedChildObj = childObj.copy(properties = updatedChildProps)
            return props + (head to updatedChildObj)
        }
    }

    fun getPropertyValueAsString(propValue: Any?): String {
        return when (propValue) {
            is ObjectInstance -> {
                if (propValue.className.equals("ArrayList", ignoreCase = true) || propValue.className.equals("List", ignoreCase = true)) {
                    "[${propValue.items.joinToString(", ") { it.toDisplayString() }}]"
                } else {
                    propValue.name
                }
            }
            is ExpressionNode -> propValue.getValue().toDisplayString()
            is Value -> propValue.toDisplayString()
            is Number -> propValue.toString()
            is Boolean -> propValue.toString()
            else -> propValue?.toString() ?: ""
        }
    }

    fun getPropertyValueAsValue(propValue: Any?): Value {
        return when (propValue) {
            is ObjectInstance -> {
                if (propValue.className.equals("ArrayList", ignoreCase = true) || propValue.className.equals("List", ignoreCase = true)) {
                    Value.ListValue(propValue.items.toList())
                } else {
                    Value.Text(propValue.name)
                }
            }
            is ExpressionNode -> propValue.getValue()
            is Value -> propValue
            is Number -> Value.Number(propValue.toDouble())
            is Boolean -> Value.Bool(propValue)
            is String -> parseVariableValue(propValue)
            else -> Value.Text(propValue?.toString() ?: "")
        }
    }

    fun findObject(
        ref: String,
        ws: Workspace,
        simulation: Simulation? = null
    ): ObjectInstance? {
        val trimmed = ref.trim().removeSurrounding("\"").removeSurrounding("'")
        if (trimmed.isEmpty()) return null

        ws.objects[trimmed]?.let { return it }
        ws.objects.values.find { it.id == trimmed || it.name.equals(trimmed, ignoreCase = true) }?.let { return it }

        if (simulation != null) {
            for (targetWs in simulation.workspaces.values) {
                targetWs.objects[trimmed]?.let { return it }
                targetWs.objects.values.find { it.id == trimmed || it.name.equals(trimmed, ignoreCase = true) }?.let { return it }
            }
        }

        return null
    }

    fun resolveObjectPropertyPath(
        path: String,
        currentWorkspace: Workspace,
        simulation: Simulation?
    ): Value? {
        val parts = path.split(".")
        if (parts.size < 2) return null

        var ws = currentWorkspace
        var partIdx = 0

        if (simulation != null && simulation.workspaces.containsKey(parts[0])) {
            ws = simulation.workspaces[parts[0]]!!
            partIdx = 1
        }

        if (partIdx >= parts.size) return null

        val currentObjName = parts[partIdx]
        var currentObj = findObject(currentObjName, ws, simulation)

        if (currentObj == null) {
            val rawVarVal = ws.variables[currentObjName] ?: ws.variables[currentObjName.lowercase()]
            if (rawVarVal != null && partIdx == parts.size - 1) {
                return parseVariableValue(rawVarVal)
            }
            return null
        }

        partIdx++

        while (partIdx < parts.size) {
            val obj = currentObj ?: return null
            val propName = parts[partIdx]

            if (obj.className.equals("ArrayList", ignoreCase = true) || obj.className.equals("List", ignoreCase = true)) {
                when (propName.lowercase()) {
                    "size", "length", "hossz", "méret", "meret" -> return Value.Number(obj.items.size.toDouble())
                    "isempty", "ures", "üres" -> return Value.Bool(obj.items.isEmpty())
                    "first", "elso", "első" -> return obj.items.firstOrNull() ?: Value.Text("")
                    "last", "utolso", "utolsó" -> return obj.items.lastOrNull() ?: Value.Text("")
                }
            }

            val propValueAny = obj.properties[propName] ?: return null

            if (partIdx == parts.size - 1) {
                return getPropertyValueAsValue(propValueAny)
            } else {
                if (propValueAny is ObjectInstance) {
                    currentObj = propValueAny
                } else {
                    val nextObjName = getPropertyValueAsString(propValueAny).trim().removeSurrounding("\"").removeSurrounding("'")
                    val nextObj = ws.objects[nextObjName] ?: return null
                    currentObj = nextObj
                }
                partIdx++
            }
        }

        return null
    }

    fun updateObjectPropertyPath(
        path: String,
        newValueStr: String,
        currentWorkspace: Workspace,
        simulation: Simulation
    ): Simulation {
        val parts = path.split(".")
        if (parts.size < 2) return simulation

        var wsName = currentWorkspace.name
        var ws = currentWorkspace
        var partIdx = 0

        if (simulation.workspaces.containsKey(parts[0])) {
            wsName = parts[0]
            ws = simulation.workspaces[wsName]!!
            partIdx = 1
        }

        if (partIdx >= parts.size) return simulation

        val rootObjName = parts[partIdx]
        val rootObj = ws.objects[rootObjName] ?: return simulation

        val updatedRootObj = updateNestedObjectProperty(rootObj, parts.subList(partIdx + 1, parts.size), newValueStr, ws, simulation)

        val updatedObjects = ws.objects + (rootObjName to updatedRootObj)
        val updatedWs = ws.copy(objects = updatedObjects)
        val updatedWorkspaces = simulation.workspaces + (wsName to updatedWs)

        return simulation.copy(workspaces = updatedWorkspaces)
    }

    private fun updateNestedObjectProperty(
        obj: ObjectInstance,
        pathSegments: List<String>,
        newValueStr: String,
        ws: Workspace,
        simulation: Simulation? = null
    ): ObjectInstance {
        if (pathSegments.isEmpty()) return obj

        val propName = pathSegments[0]

        if (pathSegments.size == 1) {
            val classDef = findClassDef(obj.className, ws, simulation)
            val propType = classDef?.properties?.get(propName) ?: "StringNode"
            val isClassType = findClassDef(propType, ws, simulation) != null || propType.equals("ArrayList", ignoreCase = true)
            val typedVal = if (isClassType && newValueStr.isEmpty()) {
                StringNode("")
            } else {
                createTypedPropertyValue(propType, newValueStr)
            }
            val updatedProps = obj.properties + (propName to typedVal)
            return obj.copy(properties = updatedProps)
        } else {
            val existingPropVal = obj.properties[propName]
            val classDef = findClassDef(obj.className, ws, simulation)
            val propType = classDef?.properties?.get(propName) ?: "ClassDef"
            val childObj: ObjectInstance = when (existingPropVal) {
                is ObjectInstance -> existingPropVal
                else -> {
                    val subName = getPropertyValueAsString(existingPropVal).trim().removeSurrounding("\"").removeSurrounding("'")
                    ws.objects[subName] ?: run {
                        val subClassDef = findClassDef(propType, ws, simulation)
                        val subProps = mutableMapOf<String, Any>()
                        subClassDef?.properties?.forEach { (sName, sType) ->
                            subProps[sName] = createTypedPropertyValue(sType, "")
                        }
                        ObjectInstance(
                            name = "${obj.name}_$propName",
                            className = propType,
                            properties = subProps.toMap()
                        )
                    }
                }
            }
            val updatedSubObj = updateNestedObjectProperty(childObj, pathSegments.subList(1, pathSegments.size), newValueStr, ws, simulation)
            val updatedProps = obj.properties + (propName to updatedSubObj)
            return obj.copy(properties = updatedProps)
        }
    }

    fun updateObjectPropertyObject(
        path: String,
        newSubObj: ObjectInstance,
        currentWorkspace: Workspace,
        simulation: Simulation
    ): Simulation {
        val parts = path.split(".")
        if (parts.size < 2) return simulation

        var wsName = currentWorkspace.name
        var ws = currentWorkspace
        var partIdx = 0

        if (simulation.workspaces.containsKey(parts[0])) {
            wsName = parts[0]
            ws = simulation.workspaces[wsName]!!
            partIdx = 1
        }

        if (partIdx >= parts.size) return simulation

        val rootObjName = parts[partIdx]
        val rootObj = ws.objects[rootObjName] ?: return simulation

        val updatedRootObj = updateNestedObjectObject(rootObj, parts.subList(partIdx + 1, parts.size), newSubObj, ws, simulation)

        val updatedObjects = ws.objects + (rootObjName to updatedRootObj)
        val updatedWs = ws.copy(objects = updatedObjects)
        val updatedWorkspaces = simulation.workspaces + (wsName to updatedWs)

        return simulation.copy(workspaces = updatedWorkspaces)
    }

    private fun updateNestedObjectObject(
        obj: ObjectInstance,
        pathSegments: List<String>,
        newSubObj: ObjectInstance,
        ws: Workspace,
        simulation: Simulation? = null
    ): ObjectInstance {
        if (pathSegments.isEmpty()) return obj

        val propName = pathSegments[0]

        if (pathSegments.size == 1) {
            val updatedProps = obj.properties + (propName to newSubObj)
            return obj.copy(properties = updatedProps)
        } else {
            val existingPropVal = obj.properties[propName]
            val classDef = findClassDef(obj.className, ws, simulation)
            val propType = classDef?.properties?.get(propName) ?: "ClassDef"
            val childObj: ObjectInstance = when (existingPropVal) {
                is ObjectInstance -> existingPropVal
                else -> {
                    val subName = getPropertyValueAsString(existingPropVal).trim().removeSurrounding("\"").removeSurrounding("'")
                    ws.objects[subName] ?: run {
                        val subClassDef = findClassDef(propType, ws, simulation)
                        val subProps = mutableMapOf<String, Any>()
                        subClassDef?.properties?.forEach { (sName, sType) ->
                            subProps[sName] = createTypedPropertyValue(sType, "")
                        }
                        ObjectInstance(
                            name = "${obj.name}_$propName",
                            className = propType,
                            properties = subProps.toMap()
                        )
                    }
                }
            }
            val updatedChild = updateNestedObjectObject(childObj, pathSegments.subList(1, pathSegments.size), newSubObj, ws, simulation)
            val updatedProps = obj.properties + (propName to updatedChild)
            return obj.copy(properties = updatedProps)
        }
    }

    fun findClassDef(className: String, ws: Workspace, simulation: Simulation?): ClassDef? {
        if (className.contains(".") && simulation != null) {
            val parts = className.split(".")
            if (parts.size == 2) {
                simulation.workspaces[parts[0]]?.classDefs?.get(parts[1])?.let { return it }
            }
        }
        ws.classDefs[className]?.let { return it }
        if (simulation != null) {
            simulation.workspaces.values.forEach { targetWs ->
                targetWs.classDefs[className]?.let { return it }
            }
        }
        return null
    }

    fun findObjectInstanceByPath(
        path: String,
        currentWorkspace: Workspace,
        simulation: Simulation? = null
    ): ObjectInstance? {
        val trimmedPath = path.trim()
        if (trimmedPath.isEmpty()) return null

        var ws = currentWorkspace
        val parts = trimmedPath.split(".")
        var partIdx = 0

        if (simulation != null && parts.size > 1 && simulation.workspaces.containsKey(parts[0])) {
            ws = simulation.workspaces[parts[0]]!!
            partIdx = 1
        }

        if (partIdx >= parts.size) return null

        val rootObjName = parts[partIdx]
        var currentObj = findObject(rootObjName, ws, simulation) ?: return null
        partIdx++

        while (partIdx < parts.size) {
            val propName = parts[partIdx]
            val propValueAny = currentObj.properties[propName] ?: currentObj.properties[propName.lowercase()] ?: return null

            if (propValueAny is ObjectInstance) {
                currentObj = propValueAny
            } else {
                val nextObjName = getPropertyValueAsString(propValueAny).trim().removeSurrounding("\"").removeSurrounding("'")
                val nextObj = findObject(nextObjName, ws, simulation) ?: return null
                currentObj = nextObj
            }
            partIdx++
        }

        return currentObj
    }

    fun resolveListElementValue(
        value: Value,
        ws: Workspace,
        simulation: Simulation? = null
    ): Value {
        val strVal = value.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
        if (strVal.isEmpty()) return value
        val targetObj = findObject(strVal, ws, simulation)
        return if (targetObj != null) {
            Value.Text(targetObj.id)
        } else {
            value
        }
    }
}
