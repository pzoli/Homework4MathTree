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

class ObjectRefsAdminActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val objectRefsList = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_OBJECT_REFS, ArrayList::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(EXTRA_OBJECT_REFS) as? ArrayList<*>
        }
        val objectRefsMap = objectRefsList?.filterIsInstance<ObjectInstance>()?.associateBy { it.id } ?: emptyMap()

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
            if (obj.className != "ObjectRefNode" || !objectsMap.containsKey(obj.name)) {
                objectsMap[obj.name] = obj
            }
        }

        setContent {
            Homework4MathTreeTheme {
                ObjectRefsAdminScreen(
                    initialObjectRefs = objectRefsMap,
                    classDefsMap = classDefsMap,
                    initialObjectsMap = objectsMap,
                    onSave = { updatedRefs, updatedObjects ->
                        val resultIntent = Intent().apply {
                            putExtra(EXTRA_OBJECT_REFS, ArrayList(updatedRefs.values))
                            putExtra(EXTRA_OBJECTS_LIST, ArrayList(updatedObjects.values))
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
        const val EXTRA_OBJECT_REFS = "extra_object_refs"
        const val EXTRA_CLASS_DEFS_LIST = "extra_class_defs_list"
        const val EXTRA_OBJECTS_LIST = "extra_objects_list"

        fun launch(
            context: Context,
            launcher: ActivityResultLauncher<Intent>,
            objectRefs: List<ObjectInstance>,
            classDefs: List<ClassDef>,
            objects: List<ObjectInstance>
        ) {
            val intent = Intent(context, ObjectRefsAdminActivity::class.java).apply {
                putExtra(EXTRA_OBJECT_REFS, ArrayList(objectRefs))
                putExtra(EXTRA_CLASS_DEFS_LIST, ArrayList(classDefs))
                putExtra(EXTRA_OBJECTS_LIST, ArrayList(objects))
            }
            launcher.launch(intent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObjectRefsAdminScreen(
    initialObjectRefs: Map<String, ObjectInstance>,
    classDefsMap: Map<String, ClassDef>,
    initialObjectsMap: Map<String, ObjectInstance>,
    onSave: (Map<String, ObjectInstance>, Map<String, ObjectInstance>) -> Unit,
    onCancel: () -> Unit
) {
    var objectRefsState by remember { mutableStateOf(initialObjectRefs) }
    var objectsMapState by remember { mutableStateOf(initialObjectsMap) }

    val context = LocalContext.current

    val createObjectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@rememberLauncherForActivityResult
            val newObj = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                data.getSerializableExtra(ObjectInstanceEditorActivity.EXTRA_OBJECT, ObjectInstance::class.java)
            } else {
                @Suppress("DEPRECATION")
                data.getSerializableExtra(ObjectInstanceEditorActivity.EXTRA_OBJECT) as? ObjectInstance
            }
            if (newObj != null) {
                objectRefsState = objectRefsState + (newObj.id to newObj)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "📦 Referencia Tár Szerkesztő (objectRefs)",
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
                        onClick = { onSave(objectRefsState, objectsMapState) },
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
            // Header card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Összes tárolt objektum referencia: ${objectRefsState.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Minden objektum ID alapon van rögzítve az objectRefs tárban.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Button(
                        onClick = {
                            val defaultClass = classDefsMap.keys.firstOrNull() ?: "Alma"
                            ObjectInstanceEditorActivity.launch(
                                context = context,
                                launcher = createObjectLauncher,
                                defaultName = "",
                                defaultClassName = defaultClass,
                                classDefs = classDefsMap.values.toList(),
                                objects = objectsMapState.values.toList()
                            )
                        }
                    ) {
                        Text("+ Új Objektum")
                    }
                }
            }

            if (objectRefsState.isEmpty()) {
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
                            text = "Az objectRefs tár jelenleg üres.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                objectRefsState.values.forEach { obj ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "📦 ${obj.name}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    SuggestionChip(
                                        onClick = {},
                                        label = { Text("Típus: ${obj.className}", fontSize = 11.sp) }
                                    )
                                    SuggestionChip(
                                        onClick = {},
                                        label = { Text("Hivatkozások: ${obj.refCount}", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        objectRefsState = objectRefsState - obj.id
                                        objectsMapState = objectsMapState.filterValues { it.id != obj.id }
                                    }
                                ) {
                                    Text("🗑️", fontSize = 16.sp)
                                }
                            }

                            val matchingRefNode = objectsMapState.values.find {
                                ObjectPropertyResolver.getReferencedObjectId(it, null) == obj.id || it.name == obj.name
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = matchingRefNode?.id ?: "Nincs (lista / névtelen elem)",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("ObjectRefNode ID") },
                                    modifier = Modifier.weight(1.3f),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                OutlinedTextField(
                                    value = obj.id,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Objektum ID") },
                                    modifier = Modifier.weight(1.3f),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                OutlinedTextField(
                                    value = obj.refCount.toString(),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("refCount") },
                                    modifier = Modifier.weight(0.8f),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }

                            // Editable Properties section
                            Text(
                                text = "Objektum Tulajdonságai:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            val allObjectsAndRefsMap = objectRefsState.values
                                .flatMap { listOf(it.name to it, it.id to it) }
                                .toMap()

                            RecursiveObjectPropertiesEditor(
                                parentPath = obj.name,
                                properties = obj.properties,
                                className = obj.className,
                                classDefsList = classDefsMap,
                                objectsList = allObjectsAndRefsMap,
                                depth = 0,
                                commitImmediate = true,
                                onPropertyCommit = { path, valStr ->
                                    val pathSegments = path.split(".")
                                    val relativePath = if (pathSegments.size > 1) pathSegments.subList(1, pathSegments.size) else emptyList()
                                    if (relativePath.isNotEmpty()) {
                                        val propType = ObjectPropertyResolver.resolvePropertyType(obj.className, relativePath, classDefsMap)
                                        val typedVal = createTypedPropertyValue(propType, valStr)
                                        val updatedProps = updateLocalNestedPropertyValue(obj.properties, relativePath, typedVal)
                                        val updatedObj = obj.copy(properties = updatedProps)
                                        objectRefsState = objectRefsState + (obj.id to updatedObj)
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
                                    val relativePath = if (pathSegments.size > 1) pathSegments.subList(1, pathSegments.size) else emptyList()
                                    val fullRelativeSegments = relativePath + pName
                                    val updatedProps = updateLocalNestedObject(obj.properties, fullRelativeSegments, createdSubObj)
                                    val updatedObj = obj.copy(properties = updatedProps)
                                    objectRefsState = objectRefsState + (obj.id to updatedObj) + (createdSubObj.id to createdSubObj)
                                },
                                onNullifySubObject = { path ->
                                    val pathSegments = path.split(".")
                                    val relativePath = if (pathSegments.size > 1) pathSegments.subList(1, pathSegments.size) else emptyList()
                                    if (relativePath.isNotEmpty()) {
                                        val updatedProps = updateLocalNestedPropertyValue(obj.properties, relativePath, StringNode(""))
                                        val updatedObj = obj.copy(properties = updatedProps)
                                        objectRefsState = objectRefsState + (obj.id to updatedObj)
                                    }
                                },
                                onOpenListEditor = { listObj ->
                                    ListDetailActivity.launch(
                                        context = context,
                                        launcher = createObjectLauncher,
                                        listObject = listObj,
                                        classDefs = classDefsMap.values.toList(),
                                        objects = objectRefsState.values.toList()
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
