package hu.infokristaly.homework4mathtree.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.infokristaly.homework4mathtree.model.Rule
import hu.infokristaly.homework4mathtree.model.RuleParser
import hu.infokristaly.homework4mathtree.ui.theme.Homework4MathTreeTheme
import java.util.UUID

class RuleEditorActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val editingRuleIndex = intent.getIntExtra(EXTRA_RULE_INDEX, -1)
        val ruleId = intent.getStringExtra(EXTRA_RULE_ID) ?: UUID.randomUUID().toString()
        val initialName = intent.getStringExtra(EXTRA_RULE_NAME) ?: ""
        val initialLabel = intent.getStringExtra(EXTRA_RULE_LABEL) ?: "Alapértelmezett"
        val initialText = intent.getStringExtra(EXTRA_RULE_TEXT) ?: ""
        val initialChaining = intent.getBooleanExtra(EXTRA_RULE_CHAINING, true)

        val workspaceVars = intent.getStringArrayListExtra(EXTRA_WORKSPACE_VARS) ?: ArrayList()
        val workspaceFuncs = intent.getStringArrayListExtra(EXTRA_WORKSPACE_FUNCS) ?: ArrayList()
        val workspaceTimers = intent.getStringArrayListExtra(EXTRA_WORKSPACE_TIMERS) ?: ArrayList()
        val workspaceObjects = intent.getStringArrayListExtra(EXTRA_WORKSPACE_OBJECTS) ?: ArrayList()
        val workspaceObjectPaths = intent.getStringArrayListExtra(EXTRA_WORKSPACE_OBJECT_PATHS) ?: ArrayList()
        val workspaceListObjects = intent.getStringArrayListExtra(EXTRA_WORKSPACE_LIST_OBJECTS) ?: ArrayList()
        val classDefs = intent.getStringArrayListExtra(EXTRA_CLASS_DEFS) ?: ArrayList()
        val availableLabels = intent.getStringArrayListExtra(EXTRA_AVAILABLE_LABELS) ?: ArrayList()
        val workspaceNames = intent.getStringArrayListExtra(EXTRA_WORKSPACE_NAMES) ?: ArrayList()

        setContent {
            Homework4MathTreeTheme {
                RuleEditorScreen(
                    isEditing = editingRuleIndex >= 0,
                    ruleId = ruleId,
                    initialName = initialName,
                    initialLabel = initialLabel,
                    initialText = initialText,
                    initialChaining = initialChaining,
                    workspaceVars = workspaceVars,
                    workspaceFuncs = workspaceFuncs,
                    workspaceTimers = workspaceTimers,
                    workspaceObjects = workspaceObjects,
                    workspaceObjectPaths = workspaceObjectPaths,
                    workspaceListObjects = workspaceListObjects,
                    classDefs = classDefs,
                    availableLabels = availableLabels,
                    workspaceNames = workspaceNames,
                    onSave = { parsedRule ->
                        val resultIntent = Intent().apply {
                            putExtra(EXTRA_RULE_INDEX, editingRuleIndex)
                            putExtra(EXTRA_RULE, parsedRule)
                        }
                        setResult(Activity.RESULT_OK, resultIntent)
                        finish()
                    },
                    onCancel = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_RULE_INDEX = "extra_rule_index"
        const val EXTRA_RULE_ID = "extra_rule_id"
        const val EXTRA_RULE_NAME = "extra_rule_name"
        const val EXTRA_RULE_LABEL = "extra_rule_label"
        const val EXTRA_RULE_TEXT = "extra_rule_text"
        const val EXTRA_RULE_CHAINING = "extra_rule_chaining"
        const val EXTRA_RULE = "extra_rule"

        const val EXTRA_WORKSPACE_VARS = "extra_workspace_vars"
        const val EXTRA_WORKSPACE_FUNCS = "extra_workspace_funcs"
        const val EXTRA_WORKSPACE_TIMERS = "extra_workspace_timers"
        const val EXTRA_WORKSPACE_OBJECTS = "extra_workspace_objects"
        const val EXTRA_WORKSPACE_OBJECT_PATHS = "extra_workspace_object_paths"
        const val EXTRA_WORKSPACE_LIST_OBJECTS = "extra_workspace_list_objects"
        const val EXTRA_CLASS_DEFS = "extra_class_defs"
        const val EXTRA_AVAILABLE_LABELS = "extra_available_labels"
        const val EXTRA_WORKSPACE_NAMES = "extra_workspace_names"

        fun launch(
            context: Context,
            launcher: ActivityResultLauncher<Intent>,
            index: Int? = null,
            rule: Rule? = null,
            defaultRuleName: String,
            workspaceVars: List<String>,
            workspaceFuncs: List<String>,
            workspaceTimers: List<String>,
            workspaceObjects: List<String>,
            workspaceObjectPaths: List<String>,
            workspaceListObjects: List<String> = emptyList(),
            classDefs: List<String>,
            availableLabels: List<String>,
            workspaceNames: List<String> = emptyList()
        ) {
            val intent = Intent(context, RuleEditorActivity::class.java).apply {
                if (rule != null && index != null) {
                    putExtra(EXTRA_RULE_INDEX, index)
                    putExtra(EXTRA_RULE_ID, rule.id)
                    putExtra(EXTRA_RULE_NAME, rule.name)
                    putExtra(EXTRA_RULE_LABEL, rule.label)
                    putExtra(EXTRA_RULE_TEXT, rule.toRuleText())
                    putExtra(EXTRA_RULE_CHAINING, rule.mayCauseChaining)
                } else {
                    putExtra(EXTRA_RULE_INDEX, -1)
                    putExtra(EXTRA_RULE_NAME, defaultRuleName)
                    putExtra(EXTRA_RULE_LABEL, "Alapértelmezett")
                    putExtra(EXTRA_RULE_TEXT, "")
                    putExtra(EXTRA_RULE_CHAINING, true)
                }
                putStringArrayListExtra(EXTRA_WORKSPACE_VARS, ArrayList(workspaceVars))
                putStringArrayListExtra(EXTRA_WORKSPACE_FUNCS, ArrayList(workspaceFuncs))
                putStringArrayListExtra(EXTRA_WORKSPACE_TIMERS, ArrayList(workspaceTimers))
                putStringArrayListExtra(EXTRA_WORKSPACE_OBJECTS, ArrayList(workspaceObjects))
                putStringArrayListExtra(EXTRA_WORKSPACE_OBJECT_PATHS, ArrayList(workspaceObjectPaths))
                putStringArrayListExtra(EXTRA_WORKSPACE_LIST_OBJECTS, ArrayList(workspaceListObjects))
                putStringArrayListExtra(EXTRA_CLASS_DEFS, ArrayList(classDefs))
                putStringArrayListExtra(EXTRA_AVAILABLE_LABELS, ArrayList(availableLabels))
                putStringArrayListExtra(EXTRA_WORKSPACE_NAMES, ArrayList(workspaceNames))
            }
            launcher.launch(intent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleEditorScreen(
    isEditing: Boolean,
    ruleId: String,
    initialName: String,
    initialLabel: String,
    initialText: String,
    initialChaining: Boolean,
    workspaceVars: List<String>,
    workspaceFuncs: List<String>,
    workspaceTimers: List<String>,
    workspaceObjects: List<String>,
    workspaceObjectPaths: List<String>,
    workspaceListObjects: List<String>,
    classDefs: List<String>,
    availableLabels: List<String>,
    workspaceNames: List<String>,
    onSave: (Rule) -> Unit,
    onCancel: () -> Unit
) {
    var ruleNameInput by remember { mutableStateOf(initialName) }
    var ruleLabelInput by remember { mutableStateOf(initialLabel) }
    var ruleChainingInput by remember { mutableStateOf(initialChaining) }
    var ruleError by remember { mutableStateOf<String?>(null) }

    var ruleTextFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(initialText.length)
            )
        )
    }
    val ruleTextInput = ruleTextFieldValue.text

    fun setRuleTextWithCursorAtEnd(newText: String) {
        ruleTextFieldValue = TextFieldValue(
            text = newText,
            selection = TextRange(newText.length)
        )
        ruleError = null
    }

    val tokenDelimiters = remember {
        charArrayOf(' ', '\n', '\t', '(', ')', '+', '-', '*', '/', '=', '<', '>', '!', '%', ',', '"', '[', ']', ';')
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Szabály szerkesztése" else "Új Szabály (Rule Editor)",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Text("⬅️", fontSize = 18.sp)
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            try {
                                val parsedRule = RuleParser.parseRuleText(
                                    name = ruleNameInput.ifEmpty { "Szabály" },
                                    text = ruleTextInput,
                                    defaultLabel = ruleLabelInput.ifEmpty { "Alapértelmezett" },
                                    mayCauseChaining = ruleChainingInput,
                                    id = ruleId,
                                    knownObjects = workspaceObjects,
                                    knownClasses = classDefs
                                )
                                onSave(parsedRule)
                            } catch (e: Exception) {
                                ruleError = e.message ?: "Érvénytelen szabály formátum!"
                            }
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Mentés")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = ruleNameInput,
                onValueChange = { ruleNameInput = it },
                label = { Text("Szabály neve (pl. Szabály 1)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = ruleLabelInput,
                onValueChange = { ruleLabelInput = it },
                label = { Text("Címke / Tag (pl. init, Klíma, Teszt)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Láncolás (Chaining) engedélyezése
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = ruleChainingInput,
                    onCheckedChange = { ruleChainingInput = it }
                )
                Text(
                    text = "A változó módosulása indítson láncolást (Chaining)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Minta beszúrás chip-ek
            Text(text = "Minta formátumok:", style = MaterialTheme.typography.labelSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("unconditionally create object from Alma into variable alma1") },
                    label = { Text("create object variable minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if x1 > 10 then create object from Alma into property zöldAlmafa.almák") },
                    label = { Text("create object property minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if zöldAlmafa.almák.szín == \"zöld\" then conclude that zöldAlmafa.almák.szín = \"piros\"") },
                    label = { Text("zöldAlmafa.almák.szín minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if isHot == true then invoke Klíma rules") },
                    label = { Text("invoke Klíma rules minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if temp > 25 then start timer Klíma Időzítő") },
                    label = { Text("start timer minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if temp <= 20 then stop timer Klíma Időzítő") },
                    label = { Text("stop timer minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if x1 <= 10 then conclude that x1 = x1 + 2") },
                    label = { Text("x1 = x1 + 2 (Chaining)", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("unconditionally conclude that x1 = 10 + y") },
                    label = { Text("unconditionally minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("unconditionally create list kosar") },
                    label = { Text("create list minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if kosar.size < 5 then add \"alma\" to kosar") },
                    label = { Text("add to list minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if kosar[i] == \"alma\" then set kosar[i] = \"szilva\"") },
                    label = { Text("kosar[i] változó index minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if i >= 0 then insert \"körte\" into kosar at i + 1") },
                    label = { Text("insert at (i+1) minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if kosar contains \"alma\" then remove \"alma\" from kosar") },
                    label = { Text("contains & remove minta", fontSize = 11.sp) }
                )
                SuggestionChip(
                    onClick = { setRuleTextWithCursorAtEnd("if x < 10 then make a toaster message \"Figyelmeztetés: x < 10!\"") },
                    label = { Text("make a toaster message minta", fontSize = 11.sp) }
                )
            }

            // EGYETLEN SZÖVEGBEVITELI MEZŐ A SZABÁLYNAK
            OutlinedTextField(
                value = ruleTextFieldValue,
                onValueChange = {
                    ruleTextFieldValue = it
                    ruleError = null
                },
                label = { Text("Szabály Szövege (if...then...)") },
                placeholder = { Text("pl.: if kosar[i] == \"alma\" then set kosar[i] = \"szilva\"") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                maxLines = 8,
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            )

            // Prediktív Szövegbevitel (Predictive Autocomplete Suggestions)
            val lastDelimIdx = ruleTextInput.lastIndexOfAny(tokenDelimiters)
            val currentToken = if (lastDelimIdx == -1) ruleTextInput else ruleTextInput.substring(lastDelimIdx + 1)

            val predictiveSuggestions: List<String> = remember(
                ruleTextInput, currentToken, workspaceVars, workspaceFuncs, workspaceTimers,
                availableLabels, workspaceObjects, workspaceObjectPaths, workspaceListObjects, classDefs, workspaceNames
            ) {
                getPredictiveSuggestions(
                    currentText = ruleTextInput,
                    currentToken = currentToken,
                    workspaceVars = workspaceVars,
                    workspaceFuncs = workspaceFuncs,
                    workspaceTimers = workspaceTimers,
                    availableLabels = availableLabels,
                    workspaceObjects = workspaceObjects,
                    workspaceObjectPaths = workspaceObjectPaths,
                    workspaceListObjects = workspaceListObjects,
                    classDefs = classDefs,
                    workspaceNames = workspaceNames
                )
            }

            if (predictiveSuggestions.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "💡 Prediktív szövegbeviteli javaslatok:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        predictiveSuggestions.forEach { suggestion: String ->
                            SuggestionChip(
                                onClick = {
                                    val currentText = ruleTextFieldValue.text
                                    val newText = applySuggestion(currentText, suggestion, tokenDelimiters)
                                    setRuleTextWithCursorAtEnd(newText)
                                },
                                label = {
                                    Text(
                                        text = "✨ $suggestion",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            }

            ruleError?.let { err ->
                Text(
                    text = "⚠️ $err",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) {
                    Text("Mégse")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        try {
                            val parsedRule = RuleParser.parseRuleText(
                                name = ruleNameInput.ifEmpty { "Szabály" },
                                text = ruleTextInput,
                                defaultLabel = ruleLabelInput.ifEmpty { "Alapértelmezett" },
                                mayCauseChaining = ruleChainingInput,
                                id = ruleId
                            )
                            onSave(parsedRule)
                        } catch (e: Exception) {
                            ruleError = e.message ?: "Érvénytelen szabály formátum!"
                        }
                    }
                ) {
                    Text("Mentés")
                }
            }
        }
    }
}

private fun applySuggestion(currentText: String, suggestion: String, delimiters: CharArray): String {
    val currentLower = currentText.lowercase()
    val suggestionLower = suggestion.lowercase()

    var maxOverlapLen = 0
    val maxPossibleOverlap = minOf(currentText.length, suggestion.length)

    for (len in maxPossibleOverlap downTo 1) {
        val suffix = currentLower.substring(currentText.length - len)
        val prefix = suggestionLower.substring(0, len)
        if (suffix == prefix) {
            maxOverlapLen = len
            break
        }
    }

    if (maxOverlapLen > 0) {
        return currentText.substring(0, currentText.length - maxOverlapLen) + suggestion
    }

    val lastDelim = currentText.lastIndexOfAny(delimiters)
    return if (lastDelim == -1) {
        suggestion
    } else {
        currentText.substring(0, lastDelim + 1) + suggestion
    }
}

private val builtInMathFunctions = listOf(
    "sin(", "cos(", "tan(", "cot(", "sqrt(", "sqr(", "abs(", "log(", "exp(",
    "max(", "min(", "pow(", "pi", "e", "ceil(", "floor("
)

private fun getPredictiveSuggestions(
    currentText: String,
    currentToken: String,
    workspaceVars: List<String>,
    workspaceFuncs: List<String>,
    workspaceTimers: List<String>,
    availableLabels: List<String>,
    workspaceObjects: List<String>,
    workspaceObjectPaths: List<String>,
    workspaceListObjects: List<String>,
    classDefs: List<String>,
    workspaceNames: List<String>
): List<String> {
    val trimmedText = currentText.trim()
    val lowerText = trimmedText.lowercase()
    val workspaceCandidates = workspaceNames.map { "$it." }

    val formattedUserFuncs = workspaceFuncs.map { if (it.endsWith("(")) it else "$it(" }
    val allFuncCandidates = (workspaceFuncs + formattedUserFuncs + builtInMathFunctions).distinct()

    // 1. RULE STARTER CONTEXT: Empty text
    if (trimmedText.isEmpty()) {
        return listOf("if ", "unconditionally ")
    }

    // 2. TYPING THE STARTER KEYWORD AT THE VERY BEGINNING (no space yet)
    if (!trimmedText.contains(" ") && !trimmedText.contains("\n") && !trimmedText.contains("\t")) {
        val starters = listOf("if ", "unconditionally ")
        val matching = starters.filter { it.startsWith(lowerText) }
        if (matching.isNotEmpty()) return matching
    }

    // Determine if we are in an Action context (after "then" or starting with "unconditionally")
    val lastThenIndex = lowerText.lastIndexOf("then")
    val isUnconditional = lowerText.startsWith("unconditionally")
    val inActionContext = isUnconditional || (lastThenIndex != -1 && lowerText.length >= lastThenIndex + 4)

    val lastClauseText = if (lastThenIndex != -1) {
        trimmedText.substring(lastThenIndex + 4).trimStart()
    } else if (isUnconditional) {
        trimmedText.substring(15).trimStart()
    } else {
        ""
    }
    val lastClauseLower = lastClauseText.lowercase()

    // 3. ACTION CONTEXT
    if (inActionContext) {
        // If last clause is empty or user just typed "then"
        if (lastClauseLower.isEmpty() || lastClauseLower == "then") {
            return listOf(
                "conclude that ",
                "invoke ",
                "start timer ",
                "stop timer ",
                "make a toaster message ",
                "create object from ",
                "create list ",
                "add ",
                "insert ",
                "remove ",
                "remove at ",
                "set ",
                "clear "
            )
        }

        // Sub-context A: "conclude that " / "conclude " / "set "
        if (lastClauseLower.startsWith("conclude that ") || lastClauseLower.startsWith("conclude ") || lastClauseLower.startsWith("set ")) {
            val concludeCandidates = (workspaceVars + workspaceObjects + workspaceObjectPaths + listOf(" = ", "true", "false") + allFuncCandidates + workspaceCandidates).distinct()
            return filterCandidates(currentToken, concludeCandidates, workspaceListObjects, workspaceNames)
        }

        // Sub-context B: "create object from <Class>"
        if (lastClauseLower.startsWith("create object from ") || lastClauseLower.startsWith("create object ")) {
            val afterFrom = if (lastClauseLower.startsWith("create object from ")) lastClauseText.substring(19).trimStart() else lastClauseText.substring(14).trimStart()
            if (!afterFrom.lowercase().contains("into")) {
                val candidateClasses = classDefs
                val candidates = candidateClasses.map { "$it into " } + listOf("into variable ", "into property ")
                return filterCandidates(currentToken, candidates, workspaceListObjects, workspaceNames)
            }
        }

        // Sub-context B: "into variable " or "into property "
        if (lastClauseLower.contains("into variable ")) {
            return filterCandidates(currentToken, workspaceVars + workspaceObjects, workspaceListObjects, workspaceNames)
        }
        if (lastClauseLower.contains("into property ")) {
            return filterCandidates(currentToken, workspaceObjectPaths, workspaceListObjects, workspaceNames)
        }

        // Sub-context C: "invoke " / "focus on "
        if (lastClauseLower.startsWith("invoke ") || lastClauseLower.startsWith("focus on ")) {
            val candidateLabels = availableLabels.map { "$it rules" }
            return filterCandidates(currentToken, candidateLabels, workspaceListObjects, workspaceNames)
        }

        // Sub-context D: "start timer " / "stop timer "
        if (lastClauseLower.startsWith("start timer ") || lastClauseLower.startsWith("stop timer ")) {
            return filterCandidates(currentToken, workspaceTimers, workspaceListObjects, workspaceNames)
        }

        // Sub-context D2: "make a toaster message "
        if (lastClauseLower.startsWith("make a toaster message ") || lastClauseLower.startsWith("make toaster message ")) {
            val toastCandidates = (workspaceVars + workspaceObjects + workspaceObjectPaths + allFuncCandidates + workspaceCandidates).distinct()
            return filterCandidates(currentToken, toastCandidates, workspaceListObjects, workspaceNames)
        }

        // Sub-context E: "add <expr> to " / "insert <expr> into <list> at " / "remove <expr> from "
        if (lastClauseLower.contains(" to ")) {
            return filterCandidates(currentToken, workspaceObjects + allFuncCandidates, workspaceListObjects, workspaceNames)
        }
        if (lastClauseLower.contains(" into ")) {
            return filterCandidates(currentToken, workspaceObjects + listOf("at ") + allFuncCandidates, workspaceListObjects, workspaceNames)
        }
        if (lastClauseLower.contains(" from ")) {
            return filterCandidates(currentToken, workspaceObjects + allFuncCandidates, workspaceListObjects, workspaceNames)
        }

        // General Action candidates
        val actionKeywords = listOf(
            "conclude that ",
            "invoke ",
            "start timer ",
            "stop timer ",
            "make a toaster message ",
            "create object from ",
            "create list ",
            "add ",
            "insert ",
            "remove ",
            "remove at ",
            "set ",
            "clear ",
            "into variable ",
            "into property ",
            "then "
        )
        val actionCandidates = (actionKeywords + workspaceVars + workspaceObjects + workspaceObjectPaths + classDefs + allFuncCandidates + availableLabels + workspaceCandidates).distinct()
        return filterCandidates(currentToken, actionCandidates, workspaceListObjects, workspaceNames)
    }

    // 4. CONDITION CONTEXT (starts with "if ", before "then")
    if (lowerText.startsWith("if ")) {
        val conditionKeywords = listOf(
            "then ",
            "then conclude that ",
            "then invoke ",
            "then start timer ",
            "then stop timer ",
            "then make a toaster message ",
            "then create object from ",
            "contains ",
            "and ",
            "or ",
            "not ",
            "true",
            "false",
            "size",
            "isEmpty"
        )
        val condCandidates = (conditionKeywords + workspaceVars + workspaceObjects + workspaceObjectPaths + classDefs + allFuncCandidates + workspaceCandidates).distinct()
        return filterCandidates(currentToken, condCandidates, workspaceListObjects, workspaceNames)
    }

    // 5. GENERAL FALLBACK
    val fallbackCandidates = (
        listOf("if ", "unconditionally ", "then ", "conclude that ", "contains ", "and ", "or ") +
        workspaceVars + workspaceObjects + workspaceObjectPaths + classDefs + allFuncCandidates + workspaceCandidates
    ).distinct()
    return filterCandidates(currentToken, fallbackCandidates, workspaceListObjects, workspaceNames)
}

private fun filterCandidates(
    currentToken: String,
    candidates: List<String>,
    workspaceListObjects: List<String>,
    workspaceNames: List<String> = emptyList()
): List<String> {
    val trimmedToken = currentToken.trim()
    val cleanToken = trimmedToken.removeSuffix(".")

    val dynamicHelpers = mutableListOf<String>()
    val isListObject = workspaceListObjects.any { it.equals(cleanToken, ignoreCase = true) }
    if (cleanToken.isNotEmpty() && isListObject) {
        dynamicHelpers.add("$cleanToken.size")
        dynamicHelpers.add("$cleanToken.isEmpty")
        dynamicHelpers.add("$cleanToken.first")
        dynamicHelpers.add("$cleanToken.last")
        dynamicHelpers.add("$cleanToken[0]")
        dynamicHelpers.add("$cleanToken[i]")
    }

    val allCandidates = (candidates + dynamicHelpers).distinct()

    if (trimmedToken.isEmpty()) return allCandidates

    val matching = allCandidates.filter { candidate ->
        (
            (cleanToken.isNotEmpty() && candidate.startsWith("$cleanToken.", ignoreCase = true)) ||
            candidate.contains(trimmedToken, ignoreCase = true) ||
            (cleanToken.isNotEmpty() && candidate.contains(cleanToken, ignoreCase = true)) ||
            (trimmedToken.contains(".") && candidate.contains(trimmedToken.substringAfterLast("."), ignoreCase = true))
        )
    }

    return matching.sortedWith(
        compareBy<String> { candidate ->
            val candClean = candidate.trim().removeSuffix(".")
            val isWorkspace = workspaceNames.any { ws -> ws.equals(candClean, ignoreCase = true) || candidate.lowercase().startsWith("${ws.lowercase()}.") }

            when {
                cleanToken.isNotEmpty() && candidate.startsWith("$cleanToken.", ignoreCase = true) -> -1
                !isWorkspace && candidate.equals(trimmedToken, ignoreCase = true) -> 0
                !isWorkspace && candidate.startsWith(trimmedToken, ignoreCase = true) -> 0
                !isWorkspace && cleanToken.isNotEmpty() && candidate.startsWith(cleanToken, ignoreCase = true) -> 0
                !isWorkspace && candidate.split(".").any { it.startsWith(trimmedToken, ignoreCase = true) } -> 1
                !isWorkspace -> 2
                else -> 3
            }
        }.thenBy { it.length }
    ).distinct()
}
