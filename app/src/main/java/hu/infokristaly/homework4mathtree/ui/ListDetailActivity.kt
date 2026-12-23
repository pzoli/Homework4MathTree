package hu.infokristaly.homework4mathtree.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.infokristaly.homework4mathtree.model.*
import hu.infokristaly.homework4mathtree.ui.theme.Homework4MathTreeTheme

class ListDetailActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val listObject = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_LIST_OBJECT, ObjectInstance::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(EXTRA_LIST_OBJECT) as? ObjectInstance
        }

        val classDefsList = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_CLASS_DEFS_LIST, ArrayList::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(EXTRA_CLASS_DEFS_LIST) as? ArrayList<*>
        }
        val classDefsMap = classDefsList?.filterIsInstance<ClassDef>()?.associateBy { it.name } ?: emptyMap()

        val objectsList = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_OBJECTS_LIST, ArrayList::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(EXTRA_OBJECTS_LIST) as? ArrayList<*>
        }
        val objectsMap = mutableMapOf<String, ObjectInstance>()
        objectsList?.filterIsInstance<ObjectInstance>()?.forEach { obj ->
            objectsMap[obj.id] = obj
            if (!objectsMap.containsKey(obj.name)) {
                objectsMap[obj.name] = obj
            }
        }

        setContent {
            Homework4MathTreeTheme {
                ListDetailScreen(
                    initialListObject = listObject ?: ObjectInstance(name = "Lista", className = "ArrayList"),
                    classDefsMap = classDefsMap,
                    initialObjectsMap = objectsMap,
                    onSave = { updatedList, updatedObjects ->
                        val resolvedItems = updatedList.items.map { item ->
                            val strVal = if (item is Value.ObjectRefNode) item.id else item.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                            val targetObj = updatedObjects.values.find { it.id == strVal || it.name.equals(strVal, ignoreCase = true) } ?: updatedObjects[strVal]
                            if (targetObj != null) {
                                Value.ObjectRefNode(targetObj.id)
                            } else {
                                item
                            }
                        }
                        val finalUpdatedList = updatedList.copy(items = resolvedItems)

                        val allObjsMap = mutableMapOf<String, ObjectInstance>()
                        (updatedObjects.values + finalUpdatedList).forEach { obj ->
                            if (obj.className != "ObjectRefNode" || !allObjsMap.containsKey(obj.id)) {
                                allObjsMap[obj.id] = obj
                            }
                        }

                        val resultIntent = Intent().apply {
                            putExtra(EXTRA_LIST_OBJECT, finalUpdatedList)
                            putExtra(EXTRA_OBJECTS_LIST, ArrayList(allObjsMap.values))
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
        const val EXTRA_LIST_OBJECT = "extra_list_object"
        const val EXTRA_CLASS_DEFS_LIST = "extra_class_defs_list"
        const val EXTRA_OBJECTS_LIST = "extra_objects_list"

        fun launch(
            context: Context,
            launcher: ActivityResultLauncher<Intent>,
            listObject: ObjectInstance,
            classDefs: List<ClassDef>,
            objects: List<ObjectInstance>
        ) {
            val intent = Intent(context, ListDetailActivity::class.java).apply {
                putExtra(EXTRA_LIST_OBJECT, listObject)
                putExtra(EXTRA_CLASS_DEFS_LIST, ArrayList(classDefs))
                putExtra(EXTRA_OBJECTS_LIST, ArrayList(objects))
            }
            launcher.launch(intent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListDetailScreen(
    initialListObject: ObjectInstance,
    classDefsMap: Map<String, ClassDef>,
    initialObjectsMap: Map<String, ObjectInstance>,
    onSave: (ObjectInstance, Map<String, ObjectInstance>) -> Unit,
    onCancel: () -> Unit
) {
    var listObjState by remember { mutableStateOf(initialListObject) }
    var objectsMapState by remember { mutableStateOf(initialObjectsMap) }

    val context = LocalContext.current

    val listDetailLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@rememberLauncherForActivityResult
            val listObject = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                data.getSerializableExtra(ListDetailActivity.EXTRA_LIST_OBJECT, ObjectInstance::class.java)
            } else {
                @Suppress("DEPRECATION")
                data.getSerializableExtra(ListDetailActivity.EXTRA_LIST_OBJECT) as? ObjectInstance
            }
            if (listObject != null) {
                val pathSegments = listObject.name.split(".")
                val rootObjName = pathSegments[0]
                val targetObj = objectsMapState[rootObjName]
                if (targetObj != null) {
                    val relativePath = if (pathSegments.size > 1) pathSegments.subList(1, pathSegments.size) else emptyList()
                    if (relativePath.isNotEmpty()) {
                        val updatedProps = updateLocalNestedObject(targetObj.properties, relativePath, listObject)
                        val updatedObj = targetObj.copy(properties = updatedProps)
                        objectsMapState = objectsMapState + (rootObjName to updatedObj)
                    }
                }
            }
        }
    }

    var showAddItemDialog by remember { mutableStateOf(false) }
    var newItemValueInput by remember { mutableStateOf("") }
    var selectedObjNameForNewItem by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "📋 ${listObjState.name} (Lista tartalma)",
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
                        onClick = { onSave(listObjState, objectsMapState) },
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
            // Fejléc Kártya
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lista neve: ${listObjState.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Típus: ${listObjState.className} | Elemek száma: ${listObjState.items.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    listObjState = listObjState.copy(items = emptyList())
                                },
                                enabled = listObjState.items.isNotEmpty(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("🗑️ Ürítés")
                            }
                            Button(
                                onClick = {
                                    newItemValueInput = ""
                                    selectedObjNameForNewItem = null
                                    showAddItemDialog = true
                                }
                            ) {
                                Text("+ Új Elem")
                            }
                        }
                    }
                }
            }

            Text(
                text = "Lista Elemei Kibontva:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (listObjState.items.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "A lista jelenleg üres. Kattintson az '+ Új Elem' gombra elemek hozzáadásához.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                listObjState.items.forEachIndexed { index, itemValue ->
                    val rawStr = if (itemValue is Value.ObjectRefNode) itemValue.id else itemValue.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
                    val referencedObj = objectsMapState[rawStr]
                        ?: objectsMapState.values.find { it.id == rawStr }
                        ?: objectsMapState.values.find { it.name.equals(rawStr, ignoreCase = true) }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text(
                                            text = "#${index + 1}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }

                                    val itemType = getElemType(itemValue, objectsMapState)

                                    if (referencedObj != null) {
                                        Text(
                                            text = "🍏 ${referencedObj.name}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        SuggestionChip(
                                            onClick = {},
                                            label = { Text("Típus: ${referencedObj.className}", fontSize = 11.sp) }
                                        )
                                        SuggestionChip(
                                            onClick = {},
                                            label = { Text("Hivatkozások: ${referencedObj.refCount}", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                        )
                                    } else {
                                        Text(
                                            text = "🔗 Objektum ID: $rawStr",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        SuggestionChip(
                                            onClick = {},
                                            label = { Text("Típus: $itemType", fontSize = 11.sp) }
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        val updatedItems = listObjState.items.toMutableList()
                                        updatedItems.removeAt(index)
                                        listObjState = listObjState.copy(items = updatedItems.toList())
                                    }
                                ) {
                                    Text("🗑️", fontSize = 16.sp)
                                }
                            }

                            OutlinedTextField(
                                value = referencedObj?.id ?: (if (itemValue is Value.ObjectRefNode) itemValue.id else rawStr),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Objektum ID") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )

                            if (referencedObj != null) {
                                Text(
                                    text = "Objektum tulajdonságai kibontva:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                RecursiveObjectPropertiesEditor(
                                    parentPath = referencedObj.id,
                                    properties = referencedObj.properties,
                                    className = referencedObj.className,
                                    classDefsList = classDefsMap,
                                    objectsList = objectsMapState,
                                    depth = 0,
                                    commitImmediate = true,
                                    onPropertyCommit = { path, valStr ->
                                        val pathSegments = path.split(".")
                                        val rootObjId = pathSegments[0]
                                        val targetObj = objectsMapState[rootObjId]
                                            ?: objectsMapState.values.find { (it.id == rootObjId || it.name == rootObjId) && it.className != "ObjectRefNode" }
                                            ?: objectsMapState.values.find { it.id == rootObjId || it.name == rootObjId }
                                        if (targetObj != null) {
                                            val relativePath = pathSegments.subList(1, pathSegments.size)
                                            val propType = resolvePropertyType(targetObj.className, relativePath, classDefsMap)
                                            val typedVal = createTypedPropertyValue(propType, valStr)
                                            val updatedProps = updateLocalNestedPropertyValue(targetObj.properties, relativePath, typedVal)
                                            val updatedObj = targetObj.copy(properties = updatedProps)
                                            objectsMapState = objectsMapState + (targetObj.id to updatedObj) + (targetObj.name to updatedObj)
                                        }
                                    },
                                    onCreateSubObject = { pPath, pName, targetClass ->
                                        val subClassDef = classDefsMap[targetClass] ?: classDefsMap.values.find { it.name.endsWith(".$targetClass") || it.name == targetClass }
                                        val subProps = mutableMapOf<String, Any>()
                                        subClassDef?.properties?.forEach { (sName, sType) ->
                                            subProps[sName] = createTypedPropertyValue(sType, "")
                                        }
                                        val createdSubObj = ObjectInstance(
                                            name = "${pPath.replace(".", "_")}_$pName",
                                            className = targetClass,
                                            properties = subProps.toMap()
                                        )

                                        val pathSegments = pPath.split(".")
                                        val rootObjId = pathSegments[0]
                                        val targetObj = objectsMapState[rootObjId]
                                            ?: objectsMapState.values.find { (it.id == rootObjId || it.name == rootObjId) && it.className != "ObjectRefNode" }
                                            ?: objectsMapState.values.find { it.id == rootObjId || it.name == rootObjId }
                                        if (targetObj != null) {
                                            val relativePath = pathSegments.subList(1, pathSegments.size)
                                            val fullRelativeSegments = relativePath + pName
                                            val updatedProps = updateLocalNestedObject(targetObj.properties, fullRelativeSegments, createdSubObj)
                                            val updatedObj = targetObj.copy(properties = updatedProps)
                                            objectsMapState = objectsMapState + (targetObj.id to updatedObj) + (targetObj.name to updatedObj)
                                        }
                                    },
                                    onNullifySubObject = { path ->
                                        val pathSegments = path.split(".")
                                        val rootObjId = pathSegments[0]
                                        val targetObj = objectsMapState[rootObjId]
                                            ?: objectsMapState.values.find { (it.id == rootObjId || it.name == rootObjId) && it.className != "ObjectRefNode" }
                                            ?: objectsMapState.values.find { it.id == rootObjId || it.name == rootObjId }
                                        if (targetObj != null) {
                                            val relativePath = pathSegments.subList(1, pathSegments.size)
                                            val updatedProps = updateLocalNestedPropertyValue(targetObj.properties, relativePath, StringNode(""))
                                            val updatedObj = targetObj.copy(properties = updatedProps)
                                            objectsMapState = objectsMapState + (targetObj.id to updatedObj) + (targetObj.name to updatedObj)
                                        }
                                    },
                                    onOpenListEditor = { listObj ->
                                        ListDetailActivity.launch(
                                            context = context,
                                            launcher = listDetailLauncher,
                                            listObject = listObj,
                                            classDefs = classDefsMap.values.toList(),
                                            objects = objectsMapState.values.toList()
                                        )
                                    }
                                )
                            } else {
                                // SKALÁR ÉRTÉK SZERKESZTŐ
                                var primitiveInput by remember(itemValue) { mutableStateOf(itemValue.toDisplayString()) }

                                OutlinedTextField(
                                    value = primitiveInput,
                                    onValueChange = { newVal ->
                                        primitiveInput = newVal
                                        val num = newVal.toDoubleOrNull()
                                        val bool = if (newVal.lowercase() == "true") true else if (newVal.lowercase() == "false") false else null
                                        val parsedVal = when {
                                            num != null && !newVal.endsWith(".") -> Value.Number(num)
                                            bool != null -> Value.Bool(bool)
                                            else -> Value.Text(newVal)
                                        }
                                        val updatedItems = listObjState.items.toMutableList()
                                        if (index in updatedItems.indices) {
                                            updatedItems[index] = parsedVal
                                            listObjState = listObjState.copy(items = updatedItems.toList())
                                        }
                                    },
                                    label = { Text("Elem értéke (#${index + 1})") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onCancel) {
                    Text("Mégse")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { onSave(listObjState, objectsMapState) }) {
                    Text("Mentés")
                }
            }
        }
    }

    if (showAddItemDialog) {
        val uuidRegex = remember { Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$") }
        val selectableObjectNames = remember(objectsMapState) {
            objectsMapState.values
                .filter { obj ->
                    obj.className != "ObjectRefNode" &&
                    obj.name.isNotEmpty() &&
                    !uuidRegex.matches(obj.name) &&
                    !obj.name.contains("_")
                }
                .map { it.name }
                .distinct()
                .sorted()
        }

        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = { Text("Új Elem Hozzáadása a Listához") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Válasszon létező objektumot vagy adjon meg egy értéket:")

                    OutlinedTextField(
                        value = newItemValueInput,
                        onValueChange = {
                            newItemValueInput = it
                            selectedObjNameForNewItem = null
                        },
                        label = { Text("Érték vagy Objektum név") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectableObjectNames.isNotEmpty()) {
                        Text("Létező Objektumok kiválasztása:", style = MaterialTheme.typography.labelSmall)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            selectableObjectNames.forEach { oName ->
                                FilterChip(
                                    selected = selectedObjNameForNewItem == oName || newItemValueInput == oName,
                                    onClick = {
                                        selectedObjNameForNewItem = oName
                                        newItemValueInput = oName
                                    },
                                    label = { Text("🍏 $oName") }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val input = newItemValueInput.trim()
                        if (input.isNotEmpty()) {
                            val targetObj = objectsMapState.values.find {
                                it.className != "ObjectRefNode" &&
                                (it.name.equals(input, ignoreCase = true) || it.id == input)
                            } ?: objectsMapState[input]

                            val newValue = if (targetObj != null) {
                                Value.ObjectRefNode(targetObj.id)
                            } else {
                                val num = input.toDoubleOrNull()
                                val bool = if (input.lowercase() == "true" || input.lowercase() == "igaz") true else if (input.lowercase() == "false" || input.lowercase() == "hamis") false else null
                                when {
                                    num != null -> Value.Number(num)
                                    bool != null -> Value.Bool(bool)
                                    else -> Value.Text(input)
                                }
                            }
                            listObjState = listObjState.copy(items = listObjState.items + newValue)
                        }
                        showAddItemDialog = false
                    }
                ) {
                    Text("Hozzáadás")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddItemDialog = false }) {
                    Text("Mégse")
                }
            }
        )
    }
}

private fun resolvePropertyType(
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

fun getElemType(value: Value, objectsMap: Map<String, ObjectInstance>): String {
    val objId = if (value is Value.ObjectRefNode) value.id else value.toDisplayString().trim().removeSurrounding("\"").removeSurrounding("'")
    val referencedObj = objectsMap.values.find { it.id == objId } ?: objectsMap[objId] ?: objectsMap.values.find { it.name.equals(objId, ignoreCase = true) }
    if (referencedObj != null) {
        return referencedObj.className
    }
    return when (value) {
        is Value.Number -> "NumberNode"
        is Value.Bool -> "BooleanNode"
        is Value.Text -> "StringNode"
        is Value.ListValue -> "ArrayList"
        is Value.ObjectRefNode -> "ObjectRefNode"
    }
}
