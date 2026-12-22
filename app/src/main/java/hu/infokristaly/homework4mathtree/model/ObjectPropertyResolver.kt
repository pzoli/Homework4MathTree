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
            "ArrayList", "List" -> {
                ObjectInstance(
                    name = "",
                    className = "ArrayList",
                    properties = emptyMap(),
                    items = emptyList()
                )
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

    fun getReferencedObjectId(obj: ObjectInstance, ws: Workspace? = null): String {
        val refProp = obj.properties["refId"]
        val targetId = when (refProp) {
            is Value.ObjectRefNode -> refProp.id
            is Value.Text -> refProp.value
            is ExpressionNode -> refProp.getValue().toDisplayString()
            is String -> refProp
            else -> obj.id
        }
        if (ws != null && (targetId == obj.id || !ws.objectRefs.containsKey(targetId))) {
            val matchedObj = ws.objectRefs[targetId]
                ?: ws.objectRefs.values.find { it.name.equals(obj.name, ignoreCase = true) }
            if (matchedObj != null) {
                return matchedObj.id
            }
        }
        return targetId
    }

    fun getReferencedObjectId(obj: ObjectInstance): String = getReferencedObjectId(obj, null)

    fun createObjectRefNode(name: String, targetObjId: String, existingRefNodeId: String? = null): ObjectInstance {
        return ObjectInstance(
            id = existingRefNodeId ?: java.util.UUID.randomUUID().toString(),
            name = name,
            className = "ObjectRefNode",
            properties = mapOf("refId" to Value.ObjectRefNode(targetObjId))
        )
    }

    fun findObject(
        ref: String,
        ws: Workspace,
        simulation: Simulation? = null
    ): ObjectInstance? {
        val trimmed = ref.trim().removeSurrounding("\"").removeSurrounding("'")
        if (trimmed.isEmpty()) return null

        ws.objectRefs[trimmed]?.let { return it }

        val objInObjects = ws.objects[trimmed]
            ?: ws.objects.values.find { it.id == trimmed || it.name.equals(trimmed, ignoreCase = true) }
        if (objInObjects != null) {
            val targetId = getReferencedObjectId(objInObjects, ws)
            ws.objectRefs[targetId]?.let { return it }
            if (objInObjects.className != "ObjectRefNode") {
                return objInObjects
            }
        }

        ws.objectRefs.values.lastOrNull { it.name.equals(trimmed, ignoreCase = true) }?.let { return it }

        if (simulation != null) {
            for (targetWs in simulation.workspaces.values) {
                targetWs.objectRefs[trimmed]?.let { return it }
                val targetObjInObjects = targetWs.objects[trimmed]
                    ?: targetWs.objects.values.find { it.id == trimmed || it.name.equals(trimmed, ignoreCase = true) }
                if (targetObjInObjects != null) {
                    val targetId = getReferencedObjectId(targetObjInObjects, targetWs)
                    targetWs.objectRefs[targetId]?.let { return it }
                    if (targetObjInObjects.className != "ObjectRefNode") {
                        return targetObjInObjects
                    }
                }
                targetWs.objectRefs.values.lastOrNull { it.name.equals(trimmed, ignoreCase = true) }?.let { return it }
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
        val rootObj = findObject(rootObjName, ws, simulation) ?: return simulation

        val updatedRootObj = updateNestedObjectProperty(rootObj, parts.subList(partIdx + 1, parts.size), newValueStr, ws, simulation)

        val refNodeObj = createObjectRefNode(rootObjName, updatedRootObj.id, ws.objects[rootObjName]?.id)
        val updatedObjects = ws.objects + (rootObjName to refNodeObj)
        val updatedRefs = ws.objectRefs + (updatedRootObj.id to updatedRootObj)
        val updatedWs = ws.copy(objects = updatedObjects, objectRefs = updatedRefs)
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

            val sourceObj = findObject(newValueStr, ws, simulation)
            val typedVal = if (sourceObj != null) {
                sourceObj.copy(
                    id = sourceObj.id,
                    name = "${obj.name}_$propName"
                )
            } else if (isClassType && newValueStr.isEmpty()) {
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
        val rootObj = findObject(rootObjName, ws, simulation) ?: return simulation

        val updatedRootObj = updateNestedObjectObject(rootObj, parts.subList(partIdx + 1, parts.size), newSubObj, ws, simulation)

        val refNodeObj = createObjectRefNode(rootObjName, updatedRootObj.id, ws.objects[rootObjName]?.id)
        val updatedObjects = ws.objects + (rootObjName to refNodeObj)
        val updatedRefs = ws.objectRefs + (updatedRootObj.id to updatedRootObj)
        val updatedWs = ws.copy(objects = updatedObjects, objectRefs = updatedRefs)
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
            val updatedProps = obj.properties.filterKeys { it.isNotEmpty() } + (propName to newSubObj)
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
            val updatedProps = obj.properties.filterKeys { it.isNotEmpty() } + (propName to updatedChild)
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
            val propValueAny = currentObj.properties[propName] ?: currentObj.properties[propName.lowercase()]

            if (propValueAny is ObjectInstance) {
                currentObj = propValueAny
            } else if (propValueAny != null) {
                val nextObjName = getPropertyValueAsString(propValueAny).trim().removeSurrounding("\"").removeSurrounding("'")
                val nextObj = if (nextObjName.isNotEmpty()) findObject(nextObjName, ws, simulation) else null
                if (nextObj != null) {
                    currentObj = nextObj
                } else {
                    val classDef = findClassDef(currentObj.className, ws, simulation)
                    val propType = classDef?.properties?.get(propName) ?: classDef?.properties?.get(propName.lowercase())
                    if (propType != null && (propType.equals("ArrayList", ignoreCase = true) || propType.equals("List", ignoreCase = true))) {
                        val newArrayListObj = ObjectInstance(
                            name = "${currentObj.name}_$propName",
                            className = "ArrayList",
                            properties = emptyMap(),
                            items = emptyList()
                        )
                        currentObj = newArrayListObj
                    } else {
                        return null
                    }
                }
            } else {
                val classDef = findClassDef(currentObj.className, ws, simulation)
                val propType = classDef?.properties?.get(propName) ?: classDef?.properties?.get(propName.lowercase())
                if (propType != null && (propType.equals("ArrayList", ignoreCase = true) || propType.equals("List", ignoreCase = true))) {
                    val newArrayListObj = ObjectInstance(
                        name = "${currentObj.name}_$propName",
                        className = "ArrayList",
                        properties = emptyMap(),
                        items = emptyList()
                    )
                    currentObj = newArrayListObj
                } else {
                    return null
                }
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
        if (value is Value.ObjectRefNode) {
            val objInObjects = ws.objects.values.find { it.id == value.id }
            if (objInObjects != null) {
                val targetId = getReferencedObjectId(objInObjects)
                return Value.ObjectRefNode(targetId)
            }
            val targetObj = findObject(value.id, ws, simulation)
            return if (targetObj != null) Value.ObjectRefNode(targetObj.id) else value
        }
        val strVal = value.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
        if (strVal.isEmpty()) return value
        val targetObj = findObject(strVal, ws, simulation)
        return if (targetObj != null) {
            Value.ObjectRefNode(targetObj.id)
        } else {
            value
        }
    }

    fun updateRefCountsAndCleanup(workspace: Workspace): Workspace {
        var currentWs = workspace
        var changed = true
        var passes = 0
        val maxPasses = 10

        while (changed && passes < maxPasses) {
            changed = false
            passes++

            val embeddedSubObjectIds = mutableSetOf<String>()
            fun collectEmbeddedIds(obj: ObjectInstance) {
                obj.properties.values.forEach { propVal ->
                    if (propVal is ObjectInstance) {
                        embeddedSubObjectIds.add(propVal.id)
                        collectEmbeddedIds(propVal)
                    }
                }
            }
            currentWs.objects.values.forEach { collectEmbeddedIds(it) }
            currentWs.objectRefs.values.forEach { collectEmbeddedIds(it) }

            val candidateMap = mutableMapOf<String, ObjectInstance>()
            currentWs.objectRefs.values
                .filter { it.id !in embeddedSubObjectIds && it.className != "ObjectRefNode" }
                .forEach { candidateMap[it.id] = it }

            if (candidateMap.isEmpty()) break

            val refCounts = mutableMapOf<String, Int>()
            candidateMap.keys.forEach { refCounts[it] = 0 }

            currentWs.objects.values.filter { it.id !in embeddedSubObjectIds }.forEach { rootObj ->
                val targetId = getReferencedObjectId(rootObj)
                refCounts[targetId] = (refCounts[targetId] ?: 0) + 1
            }

            fun countReferencesInObj(containerObj: ObjectInstance) {
                fun inspectProp(propVal: Any?) {
                    when (propVal) {
                        is ObjectInstance -> {
                            propVal.properties.values.forEach { inspectProp(it) }
                            propVal.items.forEach { item ->
                                val strVal = if (item is Value.ObjectRefNode) item.id else item.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                                if (strVal.isNotEmpty()) {
                                    val target = candidateMap[strVal] ?: candidateMap.values.find { it.name.equals(strVal, ignoreCase = true) }
                                    if (target != null) {
                                        refCounts[target.id] = (refCounts[target.id] ?: 0) + 1
                                    }
                                }
                            }
                        }
                        else -> {
                            val strVal = getPropertyValueAsString(propVal).trim().removeSurrounding("\"").removeSurrounding("'")
                            if (strVal.isNotEmpty()) {
                                val target = candidateMap[strVal] ?: candidateMap.values.find { it.name.equals(strVal, ignoreCase = true) }
                                if (target != null && target.id != containerObj.id) {
                                    refCounts[target.id] = (refCounts[target.id] ?: 0) + 1
                                }
                            }
                        }
                    }
                }
                containerObj.properties.values.forEach { inspectProp(it) }

                containerObj.items.forEach { item ->
                    val strVal = if (item is Value.ObjectRefNode) item.id else item.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                    if (strVal.isNotEmpty()) {
                        val target = candidateMap[strVal] ?: candidateMap.values.find { it.name.equals(strVal, ignoreCase = true) }
                        if (target != null) {
                            refCounts[target.id] = (refCounts[target.id] ?: 0) + 1
                        }
                    }
                }
            }

            candidateMap.values.forEach { obj ->
                countReferencesInObj(obj)
            }

            val updatedCandidateMap = candidateMap.mapValues { (id, obj) ->
                val count = refCounts[id] ?: 0
                obj.copy(refCount = count)
            }

            val toRemoveIds = updatedCandidateMap.filter { (_, obj) ->
                obj.refCount <= 0
            }.keys

            if (toRemoveIds.isNotEmpty()) {
                changed = true
            }

            val uuidRegex = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

            fun sanitizeObj(objInst: ObjectInstance): ObjectInstance {
                val cleanedProps = objInst.properties.filterKeys { it.isNotEmpty() }.mapValues { (_, pVal) ->
                    if (pVal is ObjectInstance) sanitizeObj(pVal) else pVal
                }
                if (objInst.items.isEmpty()) return objInst.copy(properties = cleanedProps)

                val cleanedItems = objInst.items.mapNotNull { item ->
                    val strVal = if (item is Value.ObjectRefNode) item.id else item.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                    if (strVal.isEmpty()) {
                        item
                    } else {
                        val target = updatedCandidateMap[strVal]
                            ?: updatedCandidateMap.values.find { it.id == strVal || it.name.equals(strVal, ignoreCase = true) }
                            ?: currentWs.objectRefs[strVal]
                            ?: currentWs.objects[strVal]
                        if (target != null) {
                            if (target.className == "ObjectRefNode") {
                                val targetId = getReferencedObjectId(target, currentWs)
                                Value.ObjectRefNode(targetId)
                            } else {
                                Value.ObjectRefNode(target.id)
                            }
                        } else {
                            if (uuidRegex.matches(strVal)) null else item
                        }
                    }
                }
                return objInst.copy(properties = cleanedProps, items = cleanedItems)
            }

            val finalRefs = updatedCandidateMap
                .filterKeys { it !in toRemoveIds }
                .mapValues { (_, obj) -> sanitizeObj(obj) }

            val finalObjects = currentWs.objects
                .filterKeys { key -> key.isNotEmpty() && !uuidRegex.matches(key) }
                .filterValues { getReferencedObjectId(it, currentWs) !in toRemoveIds }
                .mapValues { (name, obj) ->
                    createObjectRefNode(name, getReferencedObjectId(obj, currentWs), obj.id)
                }

            currentWs = currentWs.copy(
                objects = finalObjects,
                objectRefs = finalRefs
            )
        }

        return currentWs
    }

    fun resolvePropertyType(
        rootClassName: String,
        relativePath: List<String>,
        classDefsMap: Map<String, ClassDef>
    ): String {
        var currentClass = rootClassName
        var foundType = "StringNode"
        for (i in relativePath.indices) {
            val seg = relativePath[i]
            val cDef = classDefsMap[currentClass] ?: classDefsMap.values.find { it.name.endsWith(".$currentClass") || it.name == currentClass }
            val propType = cDef?.properties?.get(seg) ?: "StringNode"
            foundType = propType
            currentClass = propType
        }
        return foundType
    }
}
