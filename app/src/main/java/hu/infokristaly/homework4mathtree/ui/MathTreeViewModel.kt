package hu.infokristaly.homework4mathtree.ui

import android.app.Application
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.infokristaly.homework4mathtree.model.ClassDef
import hu.infokristaly.homework4mathtree.model.ExpressionNode
import hu.infokristaly.homework4mathtree.model.ObjectInstance
import hu.infokristaly.homework4mathtree.model.ObjectPropertyResolver
import hu.infokristaly.homework4mathtree.model.Rule
import hu.infokristaly.homework4mathtree.model.RuleAction
import hu.infokristaly.homework4mathtree.model.Simulation
import hu.infokristaly.homework4mathtree.model.Timer
import hu.infokristaly.homework4mathtree.model.UserFunctionData
import hu.infokristaly.homework4mathtree.model.Value
import hu.infokristaly.homework4mathtree.model.Workspace
import hu.infokristaly.homework4mathtree.model.createTypedPropertyValue
import hu.infokristaly.homework4mathtree.model.findObjectInstanceByPath
import hu.infokristaly.homework4mathtree.parser.MathExpressionParser
import hu.infokristaly.homework4mathtree.parser.UserFunction
import hu.infokristaly.homework4mathtree.parser.resolveObjectPropertyPath
import hu.infokristaly.homework4mathtree.parser.updateObjectPropertyObject
import hu.infokristaly.homework4mathtree.parser.updateObjectPropertyPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private const val AUTOSAVE_FILE_NAME = "simulation_autosave.json"

data class RuleResult(
    val conditionMet: Boolean,
    val assignedValue: Value? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel a Munkaterületeket (Workspaces) tároló Szimuláció (Simulation),
 * a Szabályok (Rules), Időzítők (Timers), Osztályok (ClassDef), Objektumok (ObjectInstance)
 * és az aszinkron Process Queue kezelésére.
 * Támogatja az automatikus fájlba mentést és visszaállítást alkalmazás indításakor.
 */
class MathTreeViewModel(application: Application) : AndroidViewModel(application) {

    var simulation by mutableStateOf(Simulation())
        private set

    var selectedTab by mutableIntStateOf(0) // 0: Kártya Nézet, 1: Grafikus Ábra
        private set

    var isDegreeMode by mutableStateOf(true) // true: Fok (DEG), false: Radián (RAD)
        private set

    // Process Queue állapotok
    var isQueueProcessing by mutableStateOf(false)
        private set

    var processQueueSize by mutableIntStateOf(0)
        private set

    // Szabályok kiértékelési eredményei (ruleId -> RuleResult)
    var ruleResults by mutableStateOf(mapOf<String, RuleResult>())
        private set

    // A párbeszédablakban megtekintett szabály feltétel-fája
    var selectedRuleForTreeDialog by mutableStateOf<Rule?>(null)
        private set

    var selectedRuleConditionTree by mutableStateOf<ExpressionNode?>(null)
        private set

    // A párbeszédablakban megtekintett függvény kifejezés-fája
    var selectedFunctionForTreeDialog by mutableStateOf<UserFunctionData?>(null)
        private set

    var selectedFunctionTree by mutableStateOf<ExpressionNode?>(null)
        private set

    var errorMessage by mutableStateOf<String?>(null)

    // Aktív időzítők Coroutine Job-jai (timerId -> Job)
    private val activeTimerJobs = mutableMapOf<String, Job>()

    private val queueMutex = Mutex()

    private val parser = MathExpressionParser()

    val activeWorkspace: Workspace
        get() = simulation.getActiveWorkspace()

    val variableInputs: Map<String, String>
        get() = activeWorkspace.variables

    val userFunctionsList: List<UserFunctionData>
        get() = activeWorkspace.functions

    val rulesList: List<Rule>
        get() = activeWorkspace.rules

    val timersList: List<Timer>
        get() = activeWorkspace.timers

    val classDefsList: Map<String, ClassDef>
        get() = activeWorkspace.classDefs

    val objectsList: Map<String, ObjectInstance>
        get() = activeWorkspace.objects

    val objectRefsList: Map<String, ObjectInstance>
        get() = activeWorkspace.objectRefs

    init {
        loadAutoSaveSimulation()
        syncTimers()
    }

    /**
     * Elmenti az aktuális szimuláció JSON állapotát az alkalmazás privát tárhelyére (automatikus mentés).
     */
    private fun autoSaveSimulation() {
        try {
            val context = getApplication<Application>().applicationContext
            val file = File(context.filesDir, AUTOSAVE_FILE_NAME)
            file.writeText(simulation.toJsonString())
        } catch (_: Exception) { }
    }

    /**
     * Betölti az automatikusan elmentett szimuláció JSON-t az alkalmazás indításakor.
     */
    private fun loadAutoSaveSimulation() {
        try {
            val context = getApplication<Application>().applicationContext
            val file = File(context.filesDir, AUTOSAVE_FILE_NAME)
            if (file.exists()) {
                val jsonStr = file.readText()
                if (jsonStr.isNotEmpty()) {
                    val importedSim = Simulation.fromJsonString(jsonStr)
                    simulation = importedSim
                    evaluateRules()
                    return
                }
            }
        } catch (_: Exception) { }
        autoDetectVariables()
        evaluateRules()
    }

    /**
     * Initialization gomb: Az "init" vagy "initialization" címkéjű szabályokat
     * beteszi a Process Queue-ba és elindítja az aszinkron feldolgozást.
     */
    fun triggerInitialization() {
        val allRules = simulation.workspaces.values.flatMap { it.rules }
        val initRules = allRules.filter {
            it.label.equals("init", ignoreCase = true) ||
                it.label.equals("initialization", ignoreCase = true)
        }
        enqueueAndProcessRules(initRules)
    }

    fun switchWorkspace(workspaceName: String) {
        if (simulation.workspaces.containsKey(workspaceName)) {
            simulation = simulation.copy(activeWorkspaceName = workspaceName)
            autoDetectVariables()
            syncTimers()
            autoSaveSimulation()
        }
    }

    fun createWorkspace(workspaceName: String) {
        val trimmed = workspaceName.trim()
        if (trimmed.isEmpty()) return
        if (!simulation.workspaces.containsKey(trimmed)) {
            val newWs = Workspace(
                name = trimmed,
                variables = mapOf("x" to "10"),
                functions = emptyList(),
                rules = emptyList(),
                timers = emptyList(),
                classDefs = emptyMap(),
                objects = emptyMap()
            )
            val updatedMap = simulation.workspaces + (trimmed to newWs)
            simulation = simulation.copy(
                activeWorkspaceName = trimmed,
                workspaces = updatedMap
            )
            autoDetectVariables()
            evaluateRules()
            syncTimers()
            autoSaveSimulation()
        }
    }

    fun deleteActiveWorkspace() {
        if (simulation.workspaces.size > 1) {
            val currentName = activeWorkspace.name
            val updatedMap = simulation.workspaces - currentName
            val newActive = updatedMap.keys.first()
            simulation = simulation.copy(
                activeWorkspaceName = newActive,
                workspaces = updatedMap
            )
            autoDetectVariables()
            evaluateRules()
            syncTimers()
            autoSaveSimulation()
        }
    }

    fun updateVariableInput(varName: String, valueStr: String) {
        val updatedVars = activeWorkspace.variables + (varName to valueStr)
        val currentWs = activeWorkspace.copy(variables = updatedVars)
        updateCurrentWorkspace(currentWs)
        evaluateRulesForChange(varName)
    }

    fun addVariable(varName: String, valueStr: String, typeName: String = "StringNode") {
        val updatedVars = activeWorkspace.variables + (varName to valueStr)
        val updatedTypes = activeWorkspace.variableTypes + (varName to typeName)
        var currentWs = activeWorkspace.copy(variables = updatedVars, variableTypes = updatedTypes)

        val targetClassDef = findClassDef(typeName, activeWorkspace)
        val isClassType = targetClassDef != null || typeName.equals("ArrayList", ignoreCase = true)
        if (isClassType && !activeWorkspace.objects.containsKey(varName)) {
            val subProps = mutableMapOf<String, Any>()
            targetClassDef?.properties?.forEach { (sName, sType) ->
                subProps[sName] = createTypedPropertyValue(sType, "")
            }
            val varObj = ObjectInstance(name = varName, className = typeName, properties = subProps.toMap())
            val updatedObjects = activeWorkspace.objects + (varName to varObj)
            currentWs = currentWs.copy(objects = updatedObjects)
        }

        updateCurrentWorkspace(currentWs)
    }

    fun updateVariableType(varName: String, typeName: String) {
        val updatedTypes = activeWorkspace.variableTypes + (varName to typeName)
        var currentWs = activeWorkspace.copy(variableTypes = updatedTypes)

        val targetClassDef = findClassDef(typeName, activeWorkspace)
        val isClassType = targetClassDef != null || typeName.equals("ArrayList", ignoreCase = true)
        if (isClassType && !activeWorkspace.objects.containsKey(varName)) {
            val subProps = mutableMapOf<String, Any>()
            targetClassDef?.properties?.forEach { (sName, sType) ->
                subProps[sName] = createTypedPropertyValue(sType, "")
            }
            val varObj = ObjectInstance(name = varName, className = typeName, properties = subProps.toMap())
            val updatedObjects = activeWorkspace.objects + (varName to varObj)
            currentWs = currentWs.copy(objects = updatedObjects)
        }

        updateCurrentWorkspace(currentWs)
        validateAllRulesAndRunValid()
    }

    fun removeVariable(varName: String) {
        val updatedVars = activeWorkspace.variables - varName
        val updatedTypes = activeWorkspace.variableTypes - varName
        val updatedObjects = activeWorkspace.objects - varName
        val currentWs = activeWorkspace.copy(
            variables = updatedVars,
            variableTypes = updatedTypes,
            objects = updatedObjects
        )
        updateCurrentWorkspace(currentWs)
        validateAllRulesAndRunValid()
    }

    fun updateDegreeMode(isDegree: Boolean) {
        isDegreeMode = isDegree
        evaluateRules()
    }

    fun updateSelectedTab(tabIndex: Int) {
        selectedTab = tabIndex
    }

    fun addOrUpdateUserFunction(function: UserFunctionData, editIndex: Int? = null) {
        val updatedFuncs = activeWorkspace.functions.toMutableList()
        if ((editIndex != null) && (editIndex in updatedFuncs.indices)) {
            updatedFuncs[editIndex] = function
        } else {
            updatedFuncs.add(function)
        }
        val currentWs = activeWorkspace.copy(functions = updatedFuncs)
        updateCurrentWorkspace(currentWs)
    }

    fun removeUserFunction(index: Int) {
        if (index in activeWorkspace.functions.indices) {
            val updatedFuncs = activeWorkspace.functions.toMutableList()
            updatedFuncs.removeAt(index)
            val currentWs = activeWorkspace.copy(functions = updatedFuncs)
            updateCurrentWorkspace(currentWs)
        }
    }

    fun addOrUpdateRule(rule: Rule, editIndex: Int? = null) {
        val updatedRules = activeWorkspace.rules.toMutableList()
        if ((editIndex != null) && (editIndex in updatedRules.indices)) {
            updatedRules[editIndex] = rule
        } else {
            updatedRules.add(rule)
        }
        val currentWs = activeWorkspace.copy(rules = updatedRules)
        updateCurrentWorkspace(currentWs)

        if (!rule.isUnconditional) {
            enqueueAndProcessRules(listOf(rule))
        } else {
            validateRuleExpression(rule)
        }
    }

    fun removeRule(index: Int) {
        if (index in activeWorkspace.rules.indices) {
            val removedRule = activeWorkspace.rules[index]
            val updatedRules = activeWorkspace.rules.toMutableList()
            updatedRules.removeAt(index)
            val currentWs = activeWorkspace.copy(rules = updatedRules)
            updateCurrentWorkspace(currentWs)
            val updatedResults = ruleResults - removedRule.id
            ruleResults = updatedResults
        }
    }

    fun validateRuleExpression(rule: Rule) {
        try {
            val ruleWs = simulation.workspaces.values.find { ws -> ws.rules.any { it.id == rule.id } } ?: activeWorkspace
            val userFuncMap = ruleWs.functions.associate {
                it.name to UserFunction(it.name, it.parameters, it.expressionBody, workspaceName = ruleWs.name)
            }
            val valueVariables = ruleWs.variables.mapValues { parseVariableValue(it.value) }

            if (!rule.isUnconditional && rule.conditionExpression.isNotEmpty()) {
                val condTree = parser.parse(
                    input = rule.conditionExpression,
                    variables = valueVariables,
                    userFunctions = userFuncMap,
                    isDegreeMode = isDegreeMode,
                    simulation = simulation,
                    currentWorkspace = ruleWs
                )
                condTree.getValue()
            }
            if (rule.valueExpression.isNotEmpty() && !rule.isTimerActionRule && !rule.isFocusRule && !rule.isCreateObjectRule) {
                val valTree = parser.parse(
                    input = rule.valueExpression,
                    variables = valueVariables,
                    userFunctions = userFuncMap,
                    isDegreeMode = isDegreeMode,
                    simulation = simulation,
                    currentWorkspace = ruleWs
                )
                valTree.getValue()
            }
            if (ruleResults[rule.id]?.errorMessage != null) {
                val resultsMap = ruleResults.toMutableMap()
                resultsMap.remove(rule.id)
                ruleResults = resultsMap.toMap()
            }
        } catch (e: Exception) {
            val resultsMap = ruleResults.toMutableMap()
            resultsMap[rule.id] = RuleResult(conditionMet = false, errorMessage = e.message ?: "Hibás kifejezés")
            ruleResults = resultsMap.toMap()
        }
    }

    fun validateAllRules() {
        simulation.workspaces.values.flatMap { it.rules }.forEach { rule ->
            validateRuleExpression(rule)
        }
    }

    fun validateAllRulesAndRunValid() {
        val previouslyInvalidRuleIds = ruleResults.filter { it.value.errorMessage != null }.keys.toSet()

        validateAllRules()

        val allRules = simulation.workspaces.values.flatMap { it.rules }
        val newlyValidRules = allRules.filter { rule ->
            !rule.isUnconditional &&
            rule.isActive &&
            (previouslyInvalidRuleIds.contains(rule.id) && ruleResults[rule.id]?.errorMessage == null)
        }

        if (newlyValidRules.isNotEmpty()) {
            enqueueAndProcessRules(newlyValidRules)
        }
    }

    fun addOrUpdateTimer(timer: Timer, editIndex: Int? = null) {
        val updatedTimers = activeWorkspace.timers.toMutableList()
        if ((editIndex != null) && (editIndex in updatedTimers.indices)) {
            updatedTimers[editIndex] = timer
        } else {
            updatedTimers.add(timer)
        }
        val currentWs = activeWorkspace.copy(timers = updatedTimers)
        updateCurrentWorkspace(currentWs)
        syncTimers()
    }

    fun toggleTimerRunning(timerId: String, isRunning: Boolean) {
        val updatedWorkspaces = simulation.workspaces.mapValues { (_, ws) ->
            val updatedTimers = ws.timers.map { t ->
                if (t.id == timerId) t.copy(isRunning = isRunning) else t
            }
            ws.copy(timers = updatedTimers)
        }
        simulation = simulation.copy(workspaces = updatedWorkspaces)
        syncTimers()
        autoSaveSimulation()
    }

    fun removeTimer(index: Int) {
        if (index in activeWorkspace.timers.indices) {
            val updatedTimers = activeWorkspace.timers.toMutableList()
            val removed = updatedTimers.removeAt(index)
            activeTimerJobs[removed.id]?.cancel()
            activeTimerJobs.remove(removed.id)
            val currentWs = activeWorkspace.copy(timers = updatedTimers)
            updateCurrentWorkspace(currentWs)
            syncTimers()
        }
    }

    fun addOrUpdateClassDef(classDef: ClassDef) {
        val updatedClassDefs = activeWorkspace.classDefs + (classDef.name to classDef)
        val currentWs = activeWorkspace.copy(classDefs = updatedClassDefs)
        updateCurrentWorkspace(currentWs)
    }

    fun removeClassDef(className: String) {
        val updatedClassDefs = activeWorkspace.classDefs - className
        val currentWs = activeWorkspace.copy(classDefs = updatedClassDefs)
        updateCurrentWorkspace(currentWs)
    }

    fun addOrUpdateObject(objectInstance: ObjectInstance) {
        if (objectInstance.name.contains(".")) {
            updateObjectPropertyWithObject(objectInstance.name, objectInstance)
            return
        }
        val updatedObjects = activeWorkspace.objects + (objectInstance.name to objectInstance)
        val updatedRefs = activeWorkspace.objectRefs + (objectInstance.id to objectInstance)
        val currentWs = activeWorkspace.copy(objects = updatedObjects, objectRefs = updatedRefs)
        updateCurrentWorkspace(currentWs)
        evaluateRulesForChange(objectInstance.name)
        validateAllRulesAndRunValid()
    }

    fun removeObject(target: String) {
        val currentWs = activeWorkspace
        val targetObj = ObjectPropertyResolver.findObject(target, currentWs, simulation)
        val targetId = targetObj?.id ?: target
        val targetName = targetObj?.name ?: target

        val updatedObjects = currentWs.objects.filter { (key, obj) ->
            key != targetId && key != targetName && obj.id != targetId && !obj.name.equals(targetName, ignoreCase = true)
        }.mapValues { (_, obj) ->
            if (obj.className.equals("ArrayList", ignoreCase = true) || obj.className.equals("List", ignoreCase = true)) {
                val filteredItems = obj.items.filter { item ->
                    val str = item.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                    str != targetId && !str.equals(targetName, ignoreCase = true)
                }
                obj.copy(items = filteredItems)
            } else {
                obj
            }
        }

        val updatedWs = currentWs.copy(objects = updatedObjects)
        updateCurrentWorkspace(updatedWs)
    }

    fun updateObjectProperty(propertyPath: String, newValueStr: String) {
        val updatedSim = updateObjectPropertyPath(
            path = propertyPath,
            newValueStr = newValueStr,
            currentWorkspace = activeWorkspace,
            simulation = simulation
        )
        val ws = updatedSim.workspaces[activeWorkspace.name] ?: activeWorkspace
        val cleanedWs = ObjectPropertyResolver.updateRefCountsAndCleanup(ws)
        simulation = updatedSim.copy(workspaces = updatedSim.workspaces + (cleanedWs.name to cleanedWs))
        autoDetectVariables()
        evaluateRulesForChange(propertyPath)
        autoSaveSimulation()
        validateAllRulesAndRunValid()
    }

    fun updateObjectPropertyWithObject(propertyPath: String, newSubObj: ObjectInstance) {
        val updatedSim = updateObjectPropertyObject(
            path = propertyPath,
            newSubObj = newSubObj,
            currentWorkspace = activeWorkspace,
            simulation = simulation
        )
        val ws = updatedSim.workspaces[activeWorkspace.name] ?: activeWorkspace
        val cleanedObjects = ws.objects - propertyPath
        val cleanedWs = ObjectPropertyResolver.updateRefCountsAndCleanup(ws.copy(objects = cleanedObjects))
        val finalSim = updatedSim.copy(workspaces = updatedSim.workspaces + (cleanedWs.name to cleanedWs))

        simulation = finalSim
        autoDetectVariables()
        evaluateRulesForChange(propertyPath)
        autoSaveSimulation()
        validateAllRulesAndRunValid()
    }

    fun nullifyObjectProperty(propertyPath: String) {
        val updatedSim = updateObjectPropertyPath(
            path = propertyPath,
            newValueStr = "",
            currentWorkspace = activeWorkspace,
            simulation = simulation
        )
        val ws = updatedSim.workspaces[activeWorkspace.name] ?: activeWorkspace
        val cleanedWs = ObjectPropertyResolver.updateRefCountsAndCleanup(ws)
        simulation = updatedSim.copy(workspaces = updatedSim.workspaces + (cleanedWs.name to cleanedWs))
        autoDetectVariables()
        autoSaveSimulation()
    }

    fun updateObjectRefs(newRefs: Map<String, ObjectInstance>, newObjects: Map<String, ObjectInstance>) {
        val currentWs = activeWorkspace.copy(
            objects = newObjects,
            objectRefs = newRefs
        )
        updateCurrentWorkspace(currentWs)
    }

    fun createAndLinkSubObject(parentPath: String, propName: String, targetClassName: String) {
        val rootObjName = parentPath.split(".")[0]
        val rootObj = activeWorkspace.objects[rootObjName] ?: return
        val targetClassDef = findClassDef(targetClassName, activeWorkspace) ?: return

        val subObjName = "${parentPath.replace(".", "_")}_$propName"
        val subObjProps = mutableMapOf<String, Any>()

        targetClassDef.properties.forEach { (pName, pType) ->
            subObjProps[pName] = createTypedPropertyValue(pType, "")
        }

        val embeddedSubObj = ObjectInstance(
            name = subObjName,
            className = targetClassName,
            properties = subObjProps.toMap()
        )

        val pathSegments = parentPath.split(".")
        val relativeSegments = if (pathSegments.size > 1) pathSegments.subList(1, pathSegments.size) else emptyList()
        val fullRelativeSegments = relativeSegments + propName

        val updatedProps = hu.infokristaly.homework4mathtree.model.updateLocalNestedObject(rootObj.properties, fullRelativeSegments, embeddedSubObj)
        val updatedRootObj = rootObj.copy(properties = updatedProps)

        addOrUpdateObject(updatedRootObj)
    }

    /**
     * Megnyitja a megadott szabály feltétel-fájának megjelenítő párbeszédablakát.
     */
    fun openRuleConditionTreeDialog(rule: Rule) {
        selectedRuleForTreeDialog = rule
        try {
            val valueVariables = activeWorkspace.variables.mapValues { parseVariableValue(it.value) }
            val userFuncMap = activeWorkspace.functions.associate {
                it.name to UserFunction(it.name, it.parameters, it.expressionBody, workspaceName = activeWorkspace.name)
            }
            selectedRuleConditionTree = parser.parse(
                input = rule.conditionExpression,
                variables = valueVariables,
                userFunctions = userFuncMap,
                isDegreeMode = isDegreeMode,
                simulation = simulation
            )
        } catch (_: Exception) {
            selectedRuleConditionTree = null
        }
    }

    fun closeRuleConditionTreeDialog() {
        selectedRuleForTreeDialog = null
        selectedRuleConditionTree = null
    }

    /**
     * Megnyitja a megadott felhasználói függvény kifejezés-fájának megjelenítő párbeszédablakát.
     */
    fun openFunctionTreeDialog(function: UserFunctionData) {
        selectedFunctionForTreeDialog = function
        try {
            val sampleVars = activeWorkspace.variables.mapValues { parseVariableValue(it.value) }.toMutableMap()
            function.parameters.forEach { param ->
                if (!sampleVars.containsKey(param)) {
                    sampleVars[param] = Value.Number(1.0)
                }
            }
            val userFuncMap = activeWorkspace.functions.associate {
                it.name to UserFunction(it.name, it.parameters, it.expressionBody, workspaceName = activeWorkspace.name)
            }
            selectedFunctionTree = parser.parse(
                input = function.expressionBody,
                variables = sampleVars,
                userFunctions = userFuncMap,
                isDegreeMode = isDegreeMode,
                simulation = simulation
            )
        } catch (_: Exception) {
            selectedFunctionTree = null
        }
    }

    fun closeFunctionTreeDialog() {
        selectedFunctionForTreeDialog = null
        selectedFunctionTree = null
    }

    fun exportSimulationToJson(): String {
        return simulation.toJsonString()
    }

    fun importSimulationFromJson(jsonString: String) {
        try {
            val importedSim = Simulation.fromJsonString(jsonString)
            simulation = importedSim
            evaluateRules()
            syncTimers()
            autoSaveSimulation()
            errorMessage = null
        } catch (e: Exception) {
            errorMessage = "Érvénytelen JSON formátum: ${e.message}"
        }
    }

    /**
     * Végrehajtja azon szabályok kiértékelését, amelyek feltételeiben (conditionExpression)
     * kifejezetten hivatkozva van a megváltozott változóra vagy tulajdonság-útvonalra.
     */
    fun evaluateRulesForChange(changedPath: String) {
        val allRules = simulation.workspaces.values.flatMap { it.rules }
        val dependentRules = allRules.filter { rule ->
            rule.isActive &&
            !rule.isUnconditional &&
            rule.referencedVariables.any { isPathReferenced(it, changedPath) }
        }
        if (dependentRules.isNotEmpty()) {
            enqueueAndProcessRules(dependentRules)
        }
    }

    private fun isPathReferenced(refVar: String, changedPath: String): Boolean {
        val refLower = refVar.trim().lowercase()
        val changedLower = changedPath.trim().lowercase()

        if (refLower == changedLower) return true
        if (changedLower.endsWith(".$refLower") || refLower.endsWith(".$changedLower")) return true
        if (changedLower.startsWith("$refLower.") || refLower.startsWith("$changedLower.")) return true
        if (changedLower.startsWith("$refLower[") || refLower.startsWith("$changedLower[")) return true
        if (refLower.startsWith("$changedLower[") || refLower.startsWith("$changedLower.")) return true

        val refRoot = refLower.split('.', '[').firstOrNull() ?: refLower
        val changedRoot = changedLower.split('.', '[').firstOrNull() ?: changedLower

        for (ws in simulation.workspaces.values) {
            val refObj = ws.objects[refRoot] ?: ws.objects[refVar]
            if (refObj != null && (refObj.className.equals("ArrayList", ignoreCase = true) || refObj.className.equals("List", ignoreCase = true))) {
                val isItemInList = refObj.items.any { item ->
                    val itemStr = item.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'").lowercase()
                    itemStr == changedRoot || itemStr == changedLower
                }
                if (isItemInList) return true
            }

            val changedObj = ws.objects[changedRoot] ?: ws.objects[changedPath]
            if (changedObj != null && (changedObj.className.equals("ArrayList", ignoreCase = true) || changedObj.className.equals("List", ignoreCase = true))) {
                val isItemInList = changedObj.items.any { item ->
                    val itemStr = item.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'").lowercase()
                    itemStr == refRoot || itemStr == refLower
                }
                if (isItemInList) return true
            }
        }

        return false
    }

    /**
     * Szabályok általános kiértékelése Aszinkron módon a Process Queue használatával.
     */
    fun evaluateRules() {
        val allRules = simulation.workspaces.values.flatMap { it.rules }
        val conditionalRules = allRules.filter { !it.isUnconditional }
        enqueueAndProcessRules(conditionalRules)
        validateAllRules()
    }

    /**
     * Aszinkron ütemezett szabály-feldolgozó motor (Process Queue).
     */
    fun enqueueAndProcessRules(rulesToEnqueue: List<Rule>) {
        if (rulesToEnqueue.isEmpty()) return

        viewModelScope.launch(Dispatchers.Default) {
            queueMutex.withLock {
                val queue = ArrayDeque<Rule>()
                queue.addAll(rulesToEnqueue)

                val resultsMap = ruleResults.toMutableMap()

                var iterations = 0
                val maxIterations = 100 // Végtelen ciklus elleni védelem

                withContext(Dispatchers.Main) {
                    isQueueProcessing = true
                    processQueueSize = queue.size
                }

                while (queue.isNotEmpty() && iterations < maxIterations) {
                    iterations++
                    val currentRule = queue.removeFirst()
                    val currentRuleWs = simulation.workspaces.values.find { ws -> ws.rules.any { r -> r.id == currentRule.id } } ?: activeWorkspace
                    val currentRuleWsName = currentRuleWs.name
                    val latestRuleWs = simulation.workspaces[currentRuleWsName] ?: currentRuleWs

                    val updatedVars = latestRuleWs.variables.toMutableMap()
                    val userFuncMap = latestRuleWs.functions.associate {
                        it.name to UserFunction(it.name, it.parameters, it.expressionBody, workspaceName = latestRuleWs.name)
                    }

                    withContext(Dispatchers.Main) {
                        processQueueSize = queue.size
                    }

                    delay(50) // Késleltetés az ütemezés vizuális követhetőségéhez

                    try {
                        val latestRuleWsForCond = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                        val valueVariables = updatedVars.mapValues { parseVariableValue(it.value) }
                        val condNode = parser.parse(
                            input = currentRule.conditionExpression,
                            variables = valueVariables,
                            userFunctions = userFuncMap,
                            isDegreeMode = isDegreeMode,
                            simulation = simulation,
                            currentWorkspace = latestRuleWsForCond
                        )
                        val condMet = condNode.getValue().toBoolean()

                        if (condMet) {
                            var lastAssignedVal: Value? = null

                            for (action in currentRule.actions) {
                                val currentWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                val currentFuncMap = currentWs.functions.associate {
                                    it.name to UserFunction(it.name, it.parameters, it.expressionBody, workspaceName = currentWs.name)
                                }

                                when (action) {
                                    is RuleAction.Assignment -> {
                                        val currentValVars = updatedVars.mapValues { parseVariableValue(it.value) }
                                        val valueNode = parser.parse(
                                            input = action.valueExpression,
                                            variables = currentValVars,
                                            userFunctions = currentFuncMap,
                                            isDegreeMode = isDegreeMode,
                                            simulation = simulation,
                                            currentWorkspace = currentWs
                                        )
                                        val assignedVal = valueNode.getValue()
                                        val newDisplayStr = assignedVal.toDisplayString()
                                        lastAssignedVal = assignedVal

                                        if (action.targetVariable.contains(".")) {
                                            val parts = action.targetVariable.split(".")
                                            val targetWs = if (parts.size >= 2 && simulation.workspaces.containsKey(parts[0])) {
                                                simulation.workspaces[parts[0]]!!
                                            } else {
                                                currentWs
                                            }

                                            withContext(Dispatchers.Main) {
                                                val updatedSim = updateObjectPropertyPath(
                                                    path = action.targetVariable,
                                                    newValueStr = newDisplayStr,
                                                    currentWorkspace = targetWs,
                                                    simulation = simulation
                                                )
                                                simulation = updatedSim
                                            }

                                            if (currentRule.mayCauseChaining) {
                                                val target = action.targetVariable
                                                val allRules = simulation.workspaces.values.flatMap { it.rules }
                                                val dependentRules = allRules.filter { dependentRule ->
                                                    dependentRule.isActive &&
                                                        !dependentRule.isUnconditional &&
                                                        dependentRule.referencedVariables.any { isPathReferenced(it, target) } &&
                                                        !queue.contains(dependentRule)
                                                }
                                                queue.addAll(dependentRules)
                                            }
                                        } else {
                                            val oldValue = updatedVars[action.targetVariable]
                                            val valueChanged = oldValue != newDisplayStr

                                            withContext(Dispatchers.Main) {
                                                val freshWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                                val sourceObjName = newDisplayStr.trim().removeSurrounding("\"").removeSurrounding("'")
                                                val sourceObj = ObjectPropertyResolver.findObject(sourceObjName, freshWs, simulation)

                                                if (sourceObj != null) {
                                                    val targetObj = freshWs.objects[action.targetVariable]
                                                    val updatedTargetObj = if (targetObj != null) {
                                                        targetObj.copy(
                                                            className = sourceObj.className,
                                                            properties = sourceObj.properties,
                                                            items = sourceObj.items
                                                        )
                                                    } else {
                                                        ObjectInstance(
                                                            name = action.targetVariable,
                                                            className = sourceObj.className,
                                                            properties = sourceObj.properties,
                                                            items = sourceObj.items
                                                        )
                                                    }
                                                    val updatedObjects = freshWs.objects + (action.targetVariable to updatedTargetObj)
                                                    val updatedWs = freshWs.copy(objects = updatedObjects)
                                                    val updatedWorkspaces = simulation.workspaces + (currentRuleWsName to updatedWs)
                                                    simulation = simulation.copy(workspaces = updatedWorkspaces)
                                                    updatedVars.remove(action.targetVariable)
                                                } else {
                                                    updatedVars[action.targetVariable] = newDisplayStr
                                                }
                                            }

                                            if (valueChanged && currentRule.mayCauseChaining) {
                                                val target = action.targetVariable
                                                val allRules = simulation.workspaces.values.flatMap { it.rules }
                                                val dependentRules = allRules.filter { dependentRule ->
                                                    dependentRule.isActive &&
                                                        !dependentRule.isUnconditional &&
                                                        dependentRule.referencedVariables.any { isPathReferenced(it, target) } &&
                                                        !queue.contains(dependentRule)
                                                }
                                                queue.addAll(dependentRules)
                                            }
                                        }
                                    }

                                    is RuleAction.TimerAction -> {
                                        val allTimers = simulation.workspaces.values.flatMap { it.timers }
                                        val targetTimer = allTimers.find {
                                            it.name.equals(action.timerName, ignoreCase = true)
                                        }
                                        if (targetTimer != null) {
                                            val shouldRun = action.action.equals("start", ignoreCase = true)
                                            if (targetTimer.isRunning != shouldRun) {
                                                withContext(Dispatchers.Main) {
                                                    toggleTimerRunning(targetTimer.id, shouldRun)
                                                }
                                            }
                                        }
                                    }

                                    is RuleAction.Focus -> {
                                        val allRules = simulation.workspaces.values.flatMap { it.rules }
                                        val focusRules = allRules.filter {
                                            it.label.equals(action.focusLabel, ignoreCase = true) && !queue.contains(it)
                                        }
                                        queue.addAll(focusRules)
                                    }

                                    is RuleAction.CreateObject -> {
                                        val targetClass = action.className
                                        val target = action.target

                                        withContext(Dispatchers.Main) {
                                            val freshWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                            val targetClassDef = findClassDef(targetClass, freshWs)
                                            val isArrayList = targetClass.equals("ArrayList", ignoreCase = true) || targetClass.equals("List", ignoreCase = true)

                                            if (targetClassDef != null || isArrayList) {
                                                val subProps = mutableMapOf<String, Any>()
                                                targetClassDef?.properties?.forEach { (pName, pType) ->
                                                    subProps[pName] = createTypedPropertyValue(pType, "")
                                                }

                                                val newObjName = if (target.contains(".")) {
                                                    target.replace(".", "_")
                                                } else {
                                                    target
                                                }

                                                val newObj = ObjectInstance(
                                                    name = newObjName,
                                                    className = if (isArrayList) "ArrayList" else targetClass,
                                                    properties = subProps.toMap(),
                                                    items = emptyList()
                                                )

                                                if (target.contains(".")) {
                                                    val updatedSim = updateObjectPropertyObject(
                                                        path = target,
                                                        newSubObj = newObj,
                                                        currentWorkspace = freshWs,
                                                        simulation = simulation
                                                    )
                                                    simulation = updatedSim
                                                } else {
                                                    val updatedObjects = freshWs.objects + (target to newObj)
                                                    val updatedWs = freshWs.copy(objects = updatedObjects)
                                                    val updatedWorkspaces = simulation.workspaces + (currentRuleWsName to updatedWs)
                                                    simulation = simulation.copy(workspaces = updatedWorkspaces)
                                                }
                                            }
                                        }
                                    }

                                    is RuleAction.DeleteObject -> {
                                        withContext(Dispatchers.Main) {
                                            val freshWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                            val targetObj = ObjectPropertyResolver.findObject(action.target, freshWs, simulation)

                                            if (targetObj != null) {
                                                val targetId = targetObj.id
                                                val targetName = targetObj.name

                                                val updatedObjects = freshWs.objects.filter { (key, obj) ->
                                                    key != targetId && key != targetName && obj.id != targetId && !obj.name.equals(targetName, ignoreCase = true)
                                                }.mapValues { (_, obj) ->
                                                    if (obj.className.equals("ArrayList", ignoreCase = true) || obj.className.equals("List", ignoreCase = true)) {
                                                        val filteredItems = obj.items.filter { item ->
                                                            val str = item.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                                                            str != targetId && !str.equals(targetName, ignoreCase = true)
                                                        }
                                                        obj.copy(items = filteredItems)
                                                    } else {
                                                        obj
                                                    }
                                                }

                                                val updatedWs = freshWs.copy(objects = updatedObjects)
                                                val updatedWorkspaces = simulation.workspaces + (currentRuleWsName to updatedWs)
                                                simulation = simulation.copy(workspaces = updatedWorkspaces)
                                            } else if (action.target.contains(".")) {
                                                nullifyObjectProperty(action.target)
                                            }
                                        }
                                    }

                                    is RuleAction.ListAdd -> {
                                        val currentValVars = updatedVars.mapValues { parseVariableValue(it.value) }
                                        val evaluatedVal = parser.parse(
                                            input = action.valueExpression,
                                            variables = currentValVars,
                                            userFunctions = currentFuncMap,
                                            isDegreeMode = isDegreeMode,
                                            simulation = simulation,
                                            currentWorkspace = currentWs
                                        ).getValue()

                                        withContext(Dispatchers.Main) {
                                            val freshWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                            val existingObj = findObjectInstanceByPath(action.listName, freshWs, simulation) ?: return@withContext
                                            val resolvedVal = ObjectPropertyResolver.resolveListElementValue(evaluatedVal, freshWs, simulation)
                                            val updatedObj = existingObj.copy(items = existingObj.items + resolvedVal)
                                            val updatedSim = if (freshWs.objects.containsKey(action.listName)) {
                                                val updatedObjects = freshWs.objects + (action.listName to updatedObj)
                                                val updatedWs = freshWs.copy(objects = updatedObjects)
                                                simulation.copy(workspaces = simulation.workspaces + (currentRuleWsName to updatedWs))
                                            } else {
                                                ObjectPropertyResolver.updateObjectPropertyObject(action.listName, updatedObj, freshWs, simulation)
                                            }
                                            simulation = updatedSim

                                            if (currentRule.mayCauseChaining) {
                                                val allRules = simulation.workspaces.values.flatMap { it.rules }
                                                val dependentRules = allRules.filter { dependentRule ->
                                                    dependentRule.isActive &&
                                                        !dependentRule.isUnconditional &&
                                                        dependentRule.referencedVariables.any { isPathReferenced(it, action.listName) } &&
                                                        !queue.contains(dependentRule)
                                                }
                                                queue.addAll(dependentRules)
                                            }
                                        }
                                    }

                                    is RuleAction.ListInsert -> {
                                        val currentValVars = updatedVars.mapValues { parseVariableValue(it.value) }
                                        val indexVal = parser.parse(
                                            input = action.indexExpression,
                                            variables = currentValVars,
                                            userFunctions = currentFuncMap,
                                            isDegreeMode = isDegreeMode,
                                            simulation = simulation,
                                            currentWorkspace = currentWs
                                        ).getValue()
                                        val idx = indexVal.toDouble().toInt()

                                        val evaluatedVal = parser.parse(
                                            input = action.valueExpression,
                                            variables = currentValVars,
                                            userFunctions = currentFuncMap,
                                            isDegreeMode = isDegreeMode,
                                            simulation = simulation,
                                            currentWorkspace = currentWs
                                        ).getValue()

                                        withContext(Dispatchers.Main) {
                                            val freshWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                            val existingObj = findObjectInstanceByPath(action.listName, freshWs, simulation) ?: return@withContext
                                            val resolvedVal = ObjectPropertyResolver.resolveListElementValue(evaluatedVal, freshWs, simulation)
                                            val mutable = existingObj.items.toMutableList()
                                            val clampedIdx = idx.coerceIn(0, mutable.size)
                                            mutable.add(clampedIdx, resolvedVal)
                                            val updatedObj = existingObj.copy(items = mutable)
                                            val updatedSim = if (freshWs.objects.containsKey(action.listName)) {
                                                val updatedObjects = freshWs.objects + (action.listName to updatedObj)
                                                val updatedWs = freshWs.copy(objects = updatedObjects)
                                                simulation.copy(workspaces = simulation.workspaces + (currentRuleWsName to updatedWs))
                                            } else {
                                                ObjectPropertyResolver.updateObjectPropertyObject(action.listName, updatedObj, freshWs, simulation)
                                            }
                                            simulation = updatedSim

                                            if (currentRule.mayCauseChaining) {
                                                val allRules = simulation.workspaces.values.flatMap { it.rules }
                                                val dependentRules = allRules.filter { dependentRule ->
                                                    dependentRule.isActive &&
                                                        !dependentRule.isUnconditional &&
                                                        dependentRule.referencedVariables.any { isPathReferenced(it, action.listName) } &&
                                                        !queue.contains(dependentRule)
                                                }
                                                queue.addAll(dependentRules)
                                            }
                                        }
                                    }

                                    is RuleAction.ListRemove -> {
                                        val currentValVars = updatedVars.mapValues { parseVariableValue(it.value) }
                                        val evaluatedVal = parser.parse(
                                            input = action.valueExpression,
                                            variables = currentValVars,
                                            userFunctions = currentFuncMap,
                                            isDegreeMode = isDegreeMode,
                                            simulation = simulation,
                                            currentWorkspace = currentWs
                                        ).getValue()

                                        withContext(Dispatchers.Main) {
                                            val freshWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                            val existingObj = findObjectInstanceByPath(action.listName, freshWs, simulation)
                                            if (existingObj != null) {
                                                val mutable = existingObj.items.toMutableList()
                                                val removeIdx = mutable.indexOfFirst { elem ->
                                                    val elemObj = ObjectPropertyResolver.findObject(elem.toDisplayString(), freshWs, simulation)
                                                    val targetObj = ObjectPropertyResolver.findObject(evaluatedVal.toDisplayString(), freshWs, simulation)
                                                    if (elemObj != null && targetObj != null) {
                                                        elemObj.id == targetObj.id
                                                    } else {
                                                        when {
                                                            elem is Value.Text || evaluatedVal is Value.Text -> elem.toDisplayString() == evaluatedVal.toDisplayString()
                                                            elem is Value.Bool || evaluatedVal is Value.Bool -> elem.toBoolean() == evaluatedVal.toBoolean()
                                                            else -> kotlin.math.abs(elem.toDouble() - evaluatedVal.toDouble()) < 1e-9
                                                        }
                                                    }
                                                }
                                                if (removeIdx != -1) {
                                                    mutable.removeAt(removeIdx)
                                                    val updatedObj = existingObj.copy(items = mutable)
                                                    val updatedSim = if (freshWs.objects.containsKey(action.listName)) {
                                                        val updatedObjects = freshWs.objects + (action.listName to updatedObj)
                                                        val updatedWs = freshWs.copy(objects = updatedObjects)
                                                        simulation.copy(workspaces = simulation.workspaces + (currentRuleWsName to updatedWs))
                                                    } else {
                                                        ObjectPropertyResolver.updateObjectPropertyObject(action.listName, updatedObj, freshWs, simulation)
                                                    }
                                                    simulation = updatedSim

                                                    if (currentRule.mayCauseChaining) {
                                                        val allRules = simulation.workspaces.values.flatMap { it.rules }
                                                        val dependentRules = allRules.filter { dependentRule ->
                                                            dependentRule.isActive &&
                                                                !dependentRule.isUnconditional &&
                                                                dependentRule.referencedVariables.any { isPathReferenced(it, action.listName) } &&
                                                                !queue.contains(dependentRule)
                                                        }
                                                        queue.addAll(dependentRules)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    is RuleAction.ListRemoveAt -> {
                                        val currentValVars = updatedVars.mapValues { parseVariableValue(it.value) }
                                        val indexVal = parser.parse(
                                            input = action.indexExpression,
                                            variables = currentValVars,
                                            userFunctions = currentFuncMap,
                                            isDegreeMode = isDegreeMode,
                                            simulation = simulation,
                                            currentWorkspace = currentWs
                                        ).getValue()
                                        val idx = indexVal.toDouble().toInt()

                                        withContext(Dispatchers.Main) {
                                            val freshWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                            val existingObj = findObjectInstanceByPath(action.listName, freshWs, simulation)
                                            if (existingObj != null && idx in 0 until existingObj.items.size) {
                                                val mutable = existingObj.items.toMutableList()
                                                mutable.removeAt(idx)
                                                val updatedObj = existingObj.copy(items = mutable)
                                                val updatedSim = if (freshWs.objects.containsKey(action.listName)) {
                                                    val updatedObjects = freshWs.objects + (action.listName to updatedObj)
                                                    val updatedWs = freshWs.copy(objects = updatedObjects)
                                                    simulation.copy(workspaces = simulation.workspaces + (currentRuleWsName to updatedWs))
                                                } else {
                                                    ObjectPropertyResolver.updateObjectPropertyObject(action.listName, updatedObj, freshWs, simulation)
                                                }
                                                simulation = updatedSim

                                                if (currentRule.mayCauseChaining) {
                                                    val allRules = simulation.workspaces.values.flatMap { it.rules }
                                                    val dependentRules = allRules.filter { dependentRule ->
                                                        dependentRule.isActive &&
                                                            !dependentRule.isUnconditional &&
                                                            dependentRule.referencedVariables.any { isPathReferenced(it, action.listName) } &&
                                                            !queue.contains(dependentRule)
                                                    }
                                                    queue.addAll(dependentRules)
                                                }
                                            }
                                        }
                                    }

                                    is RuleAction.ListSet -> {
                                        val currentValVars = updatedVars.mapValues { parseVariableValue(it.value) }
                                        val indexVal = parser.parse(
                                            input = action.indexExpression,
                                            variables = currentValVars,
                                            userFunctions = currentFuncMap,
                                            isDegreeMode = isDegreeMode,
                                            simulation = simulation,
                                            currentWorkspace = currentWs
                                        ).getValue()
                                        val idx = indexVal.toDouble().toInt()

                                        val evaluatedVal = parser.parse(
                                            input = action.valueExpression,
                                            variables = currentValVars,
                                            userFunctions = currentFuncMap,
                                            isDegreeMode = isDegreeMode,
                                            simulation = simulation,
                                            currentWorkspace = currentWs
                                        ).getValue()

                                        withContext(Dispatchers.Main) {
                                            val freshWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                            val existingObj = findObjectInstanceByPath(action.listName, freshWs, simulation) ?: return@withContext
                                            val resolvedVal = ObjectPropertyResolver.resolveListElementValue(evaluatedVal, freshWs, simulation)
                                            val mutable = existingObj.items.toMutableList()

                                            if (action.propertyPath.isNullOrEmpty()) {
                                                if (idx in 0 until mutable.size) {
                                                    mutable[idx] = resolvedVal
                                                } else if (idx == mutable.size) {
                                                    mutable.add(resolvedVal)
                                                }
                                                val updatedObj = existingObj.copy(items = mutable)
                                                val updatedSim = if (freshWs.objects.containsKey(action.listName)) {
                                                    val updatedObjects = freshWs.objects + (action.listName to updatedObj)
                                                    val updatedWs = freshWs.copy(objects = updatedObjects)
                                                    simulation.copy(workspaces = simulation.workspaces + (currentRuleWsName to updatedWs))
                                                } else {
                                                    ObjectPropertyResolver.updateObjectPropertyObject(action.listName, updatedObj, freshWs, simulation)
                                                }
                                                simulation = updatedSim
                                            } else {
                                                if (idx in 0 until mutable.size) {
                                                    val itemVal = mutable[idx]
                                                    val itemObjName = itemVal.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                                                    val targetObj = freshWs.objects[itemObjName]
                                                    if (targetObj != null) {
                                                        val fullPath = "$itemObjName.${action.propertyPath}"
                                                        val valStr = evaluatedVal.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                                                        val updatedSim = updateObjectPropertyPath(
                                                            path = fullPath,
                                                            newValueStr = valStr,
                                                            currentWorkspace = freshWs,
                                                            simulation = simulation
                                                        )
                                                        simulation = updatedSim
                                                    }
                                                }
                                            }

                                            if (currentRule.mayCauseChaining) {
                                                val allRules = simulation.workspaces.values.flatMap { it.rules }
                                                val dependentRules = allRules.filter { dependentRule ->
                                                    dependentRule.isActive &&
                                                        !dependentRule.isUnconditional &&
                                                        (dependentRule.referencedVariables.any { isPathReferenced(it, action.listName) } ||
                                                         dependentRule.referencedVariables.any { action.propertyPath != null && isPathReferenced(it, action.propertyPath) }) &&
                                                        !queue.contains(dependentRule)
                                                }
                                                queue.addAll(dependentRules)
                                            }
                                        }
                                    }

                                    is RuleAction.ListClear -> {
                                        withContext(Dispatchers.Main) {
                                            val freshWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace
                                            val existingObj = findObjectInstanceByPath(action.listName, freshWs, simulation)
                                            if (existingObj != null) {
                                                val updatedObj = existingObj.copy(items = emptyList())
                                                val updatedSim = if (freshWs.objects.containsKey(action.listName)) {
                                                    val updatedObjects = freshWs.objects + (action.listName to updatedObj)
                                                    val updatedWs = freshWs.copy(objects = updatedObjects)
                                                    simulation.copy(workspaces = simulation.workspaces + (currentRuleWsName to updatedWs))
                                                } else {
                                                    ObjectPropertyResolver.updateObjectPropertyObject(action.listName, updatedObj, freshWs, simulation)
                                                }
                                                simulation = updatedSim

                                                if (currentRule.mayCauseChaining) {
                                                    val allRules = simulation.workspaces.values.flatMap { it.rules }
                                                    val dependentRules = allRules.filter { dependentRule ->
                                                        dependentRule.isActive &&
                                                            !dependentRule.isUnconditional &&
                                                            dependentRule.referencedVariables.any { isPathReferenced(it, action.listName) } &&
                                                            !queue.contains(dependentRule)
                                                    }
                                                    queue.addAll(dependentRules)
                                                }
                                            }
                                        }
                                    }

                                    is RuleAction.ShowToast -> {
                                        val currentValVars = updatedVars.mapValues { parseVariableValue(it.value) }
                                        val evaluatedVal = parser.parse(
                                            input = action.messageExpression,
                                            variables = currentValVars,
                                            userFunctions = currentFuncMap,
                                            isDegreeMode = isDegreeMode,
                                            simulation = simulation,
                                            currentWorkspace = currentWs
                                        ).getValue()
                                        val toastText = evaluatedVal.toDisplayString().removeSurrounding("\"").removeSurrounding("'")
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(getApplication(), toastText, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            }

                            resultsMap[currentRule.id] = RuleResult(conditionMet = true, assignedValue = lastAssignedVal)
                        } else {
                            resultsMap[currentRule.id] = RuleResult(conditionMet = false)
                        }
                    } catch (e: Exception) {
                        resultsMap[currentRule.id] = RuleResult(conditionMet = false, errorMessage = e.message ?: "Hibás kifejezés")
                    }

                    withContext(Dispatchers.Main) {
                        ruleResults = resultsMap.toMap()
                        val latestWs = simulation.workspaces[currentRuleWsName] ?: activeWorkspace

                        val allObjectNames = simulation.workspaces.values.flatMap { it.objects.keys }.toSet()
                        val allClassNames = simulation.workspaces.values.flatMap { it.classDefs.keys }.toSet()
                        val allWsNames = simulation.workspaces.keys.toSet()

                        val scalarVars = updatedVars.filterKeys { varName ->
                            val valStr = updatedVars[varName]?.trim()?.removeSurrounding("\"")?.removeSurrounding("'") ?: ""
                            val isObjRef = allObjectNames.contains(valStr) || allObjectNames.contains(varName)
                            val isObjOrClass = varName.contains(".") ||
                                    allObjectNames.contains(varName) ||
                                    allClassNames.contains(varName) ||
                                    allWsNames.any { it.equals(varName, ignoreCase = true) }

                            !isObjRef && !isObjOrClass
                        }

                        val mergedVars = latestWs.variables + scalarVars
                        if (mergedVars != latestWs.variables) {
                            val updatedWs = latestWs.copy(variables = mergedVars)
                            val updatedWorkspaces = simulation.workspaces + (currentRuleWsName to updatedWs)
                            simulation = simulation.copy(workspaces = updatedWorkspaces)
                        }
                        autoDetectVariables()
                    }

                }

                withContext(Dispatchers.Main) {
                    isQueueProcessing = false
                    processQueueSize = 0
                }
            }
        }
    }

    private fun syncTimers() {
        val allTimers = simulation.workspaces.values.flatMap { it.timers }
        val activeTimerIds = allTimers.filter { it.isRunning }.map { it.id }.toSet()

        activeTimerJobs.keys.toList().forEach { timerId ->
            if (!activeTimerIds.contains(timerId)) {
                activeTimerJobs[timerId]?.cancel()
                activeTimerJobs.remove(timerId)
            }
        }

        allTimers.filter { it.isRunning }.forEach { timer ->
            if (!activeTimerJobs.containsKey(timer.id)) {
                val job = viewModelScope.launch(Dispatchers.Default) {
                    while (isActive) {
                        delay(timer.intervalMillis)
                        val allRules = simulation.workspaces.values.flatMap { it.rules }
                        val targetRules = allRules.filter {
                            it.isActive && it.label.equals(timer.targetLabel, ignoreCase = true)
                        }
                        if (targetRules.isNotEmpty()) {
                            enqueueAndProcessRules(targetRules)
                        }
                    }
                }
                activeTimerJobs[timer.id] = job
            }
        }
    }

    private fun updateCurrentWorkspace(updatedWs: Workspace) {
        val cleanedWs = ObjectPropertyResolver.updateRefCountsAndCleanup(updatedWs)
        val updatedWorkspaces = simulation.workspaces + (cleanedWs.name to cleanedWs)
        simulation = simulation.copy(workspaces = updatedWorkspaces)
        autoDetectVariables()
        autoSaveSimulation()
    }

    private fun autoDetectVariables() {
        val currentWs = activeWorkspace
        val updatedVars = currentWs.variables.toMutableMap()
        var changed = false

        val allObjectNames = simulation.workspaces.values.flatMap { it.objects.keys }.toSet()

        val keysToRemove = updatedVars.keys.filter { varName ->
            val valStr = updatedVars[varName]?.trim()?.removeSurrounding("\"")?.removeSurrounding("'") ?: ""
            varName.contains(".") ||
            allObjectNames.contains(varName) ||
            allObjectNames.contains(valStr) ||
            currentWs.classDefs.containsKey(varName) ||
            simulation.workspaces.keys.any { wsName -> wsName.equals(varName, ignoreCase = true) } ||
            simulation.workspaces.values.any { ws -> ws.objects.containsKey(varName) || ws.classDefs.containsKey(varName) } ||
            simulation.workspaces.values.any { ws -> ws.classDefs.values.any { cd -> cd.properties.containsKey(varName) } } ||
            simulation.workspaces.values.any { ws ->
                ws.rules.any { rule ->
                    rule.actions.any { action ->
                        (action is RuleAction.CreateObject && (action.target.equals(varName, ignoreCase = true) || action.target.startsWith("$varName.", ignoreCase = true))) ||
                        (action is RuleAction.ListAdd && action.listName.equals(varName, ignoreCase = true)) ||
                        (action is RuleAction.ListInsert && action.listName.equals(varName, ignoreCase = true)) ||
                        (action is RuleAction.ListRemove && action.listName.equals(varName, ignoreCase = true)) ||
                        (action is RuleAction.ListRemoveAt && action.listName.equals(varName, ignoreCase = true)) ||
                        (action is RuleAction.ListSet && action.listName.equals(varName, ignoreCase = true)) ||
                        (action is RuleAction.ListClear && action.listName.equals(varName, ignoreCase = true))
                    }
                }
            }
        }
        val updatedTypes = currentWs.variableTypes.toMutableMap()
        val typeKeysToRemove = updatedTypes.keys.filter { varName ->
            !updatedVars.containsKey(varName) && (
                keysToRemove.contains(varName) ||
                allObjectNames.contains(varName) ||
                currentWs.objects.containsKey(varName) ||
                currentWs.classDefs.containsKey(varName) ||
                simulation.workspaces.values.any { ws -> ws.objects.containsKey(varName) || ws.classDefs.containsKey(varName) }
            )
        }

        if (keysToRemove.isNotEmpty()) {
            keysToRemove.forEach { updatedVars.remove(it) }
            changed = true
        }

        if (typeKeysToRemove.isNotEmpty()) {
            typeKeysToRemove.forEach { updatedTypes.remove(it) }
            changed = true
        }

        if (changed) {
            val newWs = currentWs.copy(variables = updatedVars.toMap(), variableTypes = updatedTypes.toMap())
            val updatedWorkspaces = simulation.workspaces + (newWs.name to newWs)
            simulation = simulation.copy(workspaces = updatedWorkspaces)
        }
    }

    private fun parseVariableValue(inputStr: String): Value = ObjectPropertyResolver.parseVariableValue(inputStr)

    private fun findClassDef(className: String, ws: Workspace = activeWorkspace): ClassDef? =
        ObjectPropertyResolver.findClassDef(className, ws, simulation)
}
