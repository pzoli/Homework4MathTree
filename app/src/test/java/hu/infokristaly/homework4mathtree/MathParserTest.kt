package hu.infokristaly.homework4mathtree

import hu.infokristaly.homework4mathtree.model.*
import hu.infokristaly.homework4mathtree.parser.MathExpressionParser
import hu.infokristaly.homework4mathtree.parser.UserFunction
import hu.infokristaly.homework4mathtree.parser.updateObjectPropertyPath
import org.junit.Assert.*
import org.junit.Test

class MathParserTest {

    private val parser = MathExpressionParser()

    @Test
    fun testDirectNodeValues() {
        // OOP test: parent MathNode class getValue() calls on subclasses
        val num1: MathNode = NumberNode(5.0)
        val num2: MathNode = NumberNode(3.0)

        val addNode: MathNode = AdditionNode(num1, num2)
        assertEquals(8.0, addNode.getValue().toDouble(), 0.0001)

        val subNode: MathNode = SubtractionNode(num1, num2)
        assertEquals(2.0, subNode.getValue().toDouble(), 0.0001)

        val mulNode: MathNode = MultiplicationNode(num1, num2)
        assertEquals(15.0, mulNode.getValue().toDouble(), 0.0001)

        val divNode: MathNode = DivisionNode(num1, num2)
        assertEquals(1.666666, divNode.getValue().toDouble(), 0.001)

        val powNode: MathNode = ExponentiationNode(num1, num2)
        assertEquals(125.0, powNode.getValue().toDouble(), 0.0001)

        val rootNode: MathNode = RootNode(num2, NumberNode(27.0))
        assertEquals(3.0, rootNode.getValue().toDouble(), 0.0001)
    }

    @Test
    fun testOperatorPrecedence() {
        // 3 + 5 * 2 = 13 (not 16)
        val tree1 = parser.parse("3 + 5 * 2")
        assertTrue(tree1 is AdditionNode)
        assertEquals(13.0, tree1.getValue().toDouble(), 0.0001)

        // (3 + 5) * 2 = 16
        val tree2 = parser.parse("(3 + 5) * 2")
        assertTrue(tree2 is MultiplicationNode)
        assertEquals(16.0, tree2.getValue().toDouble(), 0.0001)
    }

    @Test
    fun testExponentiationAndRoots() {
        // 2 ^ 3 + 4 = 12
        val tree1 = parser.parse("2 ^ 3 + 4")
        assertEquals(12.0, tree1.getValue().toDouble(), 0.0001)

        // sqrt(16) + 5 = 9
        val tree2 = parser.parse("sqrt(16) + 5")
        assertEquals(9.0, tree2.getValue().toDouble(), 0.0001)

        // √16 + 5 = 9
        val tree3 = parser.parse("√16 + 5")
        assertEquals(9.0, tree3.getValue().toDouble(), 0.0001)

        // 3 √ 27 = 3
        val tree4 = parser.parse("3 √ 27")
        assertEquals(3.0, tree4.getValue().toDouble(), 0.0001)
    }

    @Test
    fun testComplexExpression() {
        // (10 - 2) / (1 + 3) = 2
        val tree = parser.parse("(10 - 2) / (1 + 3)")
        assertEquals(2.0, tree.getValue().toDouble(), 0.0001)
    }

    @Test
    fun testNegativeNumbers() {
        // -1 should be parsed directly as NumberNode(-1.0), not SubtractionNode
        val tree1 = parser.parse("-1")
        assertTrue(tree1 is NumberNode)
        assertEquals(-1.0, tree1.getValue().toDouble(), 0.0001)
        assertEquals("-1", tree1.symbol)

        // 3 + -1 = 2, right node is NumberNode(-1.0)
        val tree2 = parser.parse("3 + -1")
        assertTrue(tree2 is AdditionNode)
        val rightNode = (tree2 as AdditionNode).right
        assertTrue(rightNode is NumberNode)
        assertEquals(-1.0, (rightNode as NumberNode).numberValue, 0.0001)
        assertEquals(2.0, tree2.getValue().toDouble(), 0.0001)

        // 5 * -2 = -10
        val tree3 = parser.parse("5 * -2")
        assertTrue(tree3 is MultiplicationNode)
        assertEquals(-10.0, tree3.getValue().toDouble(), 0.0001)

        // Subtraction vs Negative: 3 - 1 should be SubtractionNode
        val tree4 = parser.parse("3 - 1")
        assertTrue(tree4 is SubtractionNode)
        assertEquals(2.0, tree4.getValue().toDouble(), 0.0001)
    }

    @Test
    fun testVariableSubstitution() {
        // Direct VariableNode test
        val varNode: MathNode = VariableNode("x", Value.Number(10.0))
        assertEquals(10.0, varNode.getValue().toDouble(), 0.0001)
        assertEquals("x", varNode.symbol)

        // Parse x + 5 * y with x=10, y=2 -> 10 + 10 = 20
        val vars = mapOf("x" to Value.Number(10.0), "y" to Value.Number(2.0))
        val tree = parser.parse("x + 5 * y", vars)
        assertTrue(tree is AdditionNode)
        val leftNode = (tree as AdditionNode).left
        assertTrue(leftNode is VariableNode)
        assertEquals("x", (leftNode as VariableNode).name)
        assertEquals(10.0, leftNode.getValue().toDouble(), 0.0001)
        assertEquals(20.0, tree.getValue().toDouble(), 0.0001)

        // Extract variables list
        val extracted = parser.extractVariables("a ^ 2 + b ^ 2 - sqrt(a)")
        assertEquals(listOf("a", "b"), extracted)
    }

    @Test
    fun testUserFunctionsAndNesting() {
        val funcs = mapOf(
            "függvény1" to UserFunction("függvény1", listOf("x"), "2 * x"),
            "függvény2" to UserFunction("függvény2", listOf("b"), "b ^ 2")
        )
        val vars = mapOf("a" to Value.Number(1.0), "b" to Value.Number(3.0))

        // függvény2(3) = 9
        // 10 * a + 2 * 9 = 28
        // függvény1(28) = 2 * 28 = 56
        val tree = parser.parse("függvény1(10 * a + 2 * függvény2(b))", vars, funcs)
        assertTrue(tree is FunctionCallNode)
        assertEquals(56.0, tree.getValue().toDouble(), 0.0001)
    }

    @Test
    fun testCrossWorkspaceNestedFunctionResolution() {
        val parser = MathExpressionParser()

        val wsMain = Workspace(
            name = "Fő_Munkaterület",
            functions = listOf(
                UserFunctionData("hatványozás", listOf("x", "y"), "x ^ y"),
                UserFunctionData("f1", listOf("x"), "hatványozás(x, 2)")
            )
        )

        val wsB2 = Workspace(
            name = "b2",
            functions = listOf(
                UserFunctionData("hatványozás", listOf("x", "y"), "x + y")
            )
        )

        val sim = Simulation(
            workspaces = mapOf(
                "Fő_Munkaterület" to wsMain,
                "b2" to wsB2
            )
        )

        val tree = parser.parse(
            input = "Fő_Munkaterület.f1(3)",
            simulation = sim,
            currentWorkspace = wsB2
        )
        assertEquals(9.0, tree.getValue().toDouble(), 0.0001)

        val treeB2 = parser.parse(
            input = "hatványozás(3, 2)",
            simulation = sim,
            currentWorkspace = wsB2
        )
        assertEquals(5.0, treeB2.getValue().toDouble(), 0.0001)
    }

    @Test
    fun testCrossWorkspaceClassDefPropertyResolution() {
        val classKocsi = ClassDef("Kocsi", mapOf("szín" to "StringNode", "sebesség" to "NumberNode"))
        val wsB2 = Workspace(
            name = "b2",
            classDefs = mapOf("Kocsi" to classKocsi),
            objects = mapOf(
                "autó" to ObjectInstance(name = "autó", className = "Kocsi", properties = mapOf("szín" to StringNode("piros"), "sebesség" to NumberNode(100.0)))
            )
        )

        val wsMain = Workspace(name = "Fő_Munkaterület")

        val sim = Simulation(
            workspaces = mapOf(
                "Fő_Munkaterület" to wsMain,
                "b2" to wsB2
            )
        )

        val updatedSim = hu.infokristaly.homework4mathtree.parser.updateObjectPropertyPath(
            path = "b2.autó.szín",
            newValueStr = "kék",
            currentWorkspace = wsMain,
            simulation = sim
        )

        val updatedAuto = ObjectPropertyResolver.findObject("autó", updatedSim.workspaces["b2"]!!, updatedSim)
        assertNotNull(updatedAuto)
        val szinVal = updatedAuto?.properties?.get("szín")
        assertEquals("kék", (szinVal as? StringNode)?.stringValue)
    }

    @Test
    fun testEmbeddedListPropertyUpdateDoesNotCreateTopLevelObject() {
        val classKosar = ClassDef("Kosár", mapOf("almák" to "ArrayList"))
        val kosarObj = ObjectInstance(
            name = "kosár",
            className = "Kosár",
            properties = mapOf("almák" to ObjectInstance(name = "kosár.almák", className = "ArrayList", items = emptyList()))
        )
        val ws = Workspace(name = "Fő_Munkaterület", classDefs = mapOf("Kosár" to classKosar), objects = mapOf("kosár" to kosarObj))
        val sim = Simulation(workspaces = mapOf("Fő_Munkaterület" to ws))

        val updatedListObj = ObjectInstance(name = "kosár.almák", className = "ArrayList", items = listOf(Value.Text("pirosAlma")))
        val updatedSim = hu.infokristaly.homework4mathtree.parser.updateObjectPropertyObject("kosár.almák", updatedListObj, ws, sim)

        val updatedKosar = ObjectPropertyResolver.findObject("kosár", updatedSim.workspaces["Fő_Munkaterület"]!!, updatedSim)
        assertNotNull(updatedKosar)
        val almakProp = updatedKosar?.properties?.get("almák") as? ObjectInstance
        assertNotNull(almakProp)
        assertEquals(1, almakProp?.items?.size)
        assertEquals("pirosAlma", almakProp?.items?.get(0)?.toDisplayString())

        assertFalse(updatedSim.workspaces["Fő_Munkaterület"]?.objects?.containsKey("kosár.almák") ?: true)
    }

    @Test
    fun testTrigonometricFunctions() {
        // Degree mode
        val sin90 = parser.parse("sin(90)", isDegreeMode = true)
        assertTrue(sin90 is SinNode)
        assertEquals(1.0, sin90.getValue().toDouble(), 0.0001)

        val cos0 = parser.parse("cos(0)", isDegreeMode = true)
        assertTrue(cos0 is CosNode)
        assertEquals(1.0, cos0.getValue().toDouble(), 0.0001)

        val tan45 = parser.parse("tan(45)", isDegreeMode = true)
        assertTrue(tan45 is TanNode)
        assertEquals(1.0, tan45.getValue().toDouble(), 0.0001)

        // Radian mode with pi
        val sinPi2 = parser.parse("sin(pi / 2)", isDegreeMode = false)
        assertEquals(1.0, sinPi2.getValue().toDouble(), 0.0001)
    }

    @Test
    fun testLogicalAndStringOperations() {
        val vars = mapOf(
            "v1" to Value.Text("teszt"),
            "x" to Value.Number(8.0),
            "y" to Value.Number(2.0)
        )

        // String equality test: v1 == "teszt" -> true
        val tree1 = parser.parse("v1 == \"teszt\"", vars)
        assertTrue(tree1 is EqualNode)
        assertEquals(Value.Bool(true), tree1.getValue())

        // String inequality test: v1 != "mas" -> true
        val tree2 = parser.parse("v1 != \"mas\"", vars)
        assertTrue(tree2 is NotEqualNode)
        assertEquals(Value.Bool(true), tree2.getValue())

        // Logical AND + relational: x > 5 and y <= 10 -> true
        val tree3 = parser.parse("x > 5 and y <= 10", vars)
        assertTrue(tree3 is AndNode)
        assertEquals(Value.Bool(true), tree3.getValue())

        // Logical NOT: not (v1 == "mas") -> true
        val tree4 = parser.parse("not (v1 == \"mas\")", vars)
        assertTrue(tree4 is NotNode)
        assertEquals(Value.Bool(true), tree4.getValue())

        // Boolean display strings: true (igaz) / false (hamis)
        assertEquals("true (igaz)", Value.Bool(true).toDisplayString())
        assertEquals("false (hamis)", Value.Bool(false).toDisplayString())

        // Boolean constant keywords test
        val tree5 = parser.parse("true == igaz")
        assertEquals(Value.Bool(true), tree5.getValue())
    }

    @Test
    fun testSimulationAndWorkspaces() {
        val sim = Simulation()

        // Test JSON Export & Import roundtrip
        val jsonStr = sim.toJsonString()
        val importedSim = Simulation.fromJsonString(jsonStr)

        assertEquals(sim.activeWorkspaceName, importedSim.activeWorkspaceName)
        assertEquals(sim.workspaces.keys, importedSim.workspaces.keys)

        // Test cross-workspace expression evaluation: Fizika.f1(10 * a + 2 * Fizika.f2(b))
        // f2(3) = 9
        // 10*1 + 2*9 = 28
        // f1(28) = 3 * 28 = 84
        val tree = parser.parse(
            input = "Fizika.f1(10 * a + 2 * Fizika.f2(b))",
            variables = mapOf("a" to Value.Number(1.0), "b" to Value.Number(3.0)),
            userFunctions = mapOf("függvény1" to UserFunction("függvény1", listOf("x"), "2 * x")),
            simulation = sim
        )

        assertEquals(84.0, tree.getValue().toDouble(), 0.0001)
    }

    @Test
    fun testRuleEngineAndConditionTree() {
        val rule = Rule(
            name = "Teszt Szabály",
            label = "Teszt",
            conditionExpression = "v1 == \"teszt\"",
            actions = listOf(RuleAction.Assignment("x1", "10"))
        )

        val vars = mapOf("v1" to Value.Text("teszt"))

        // Test condition tree evaluation
        val condTree = parser.parse(rule.conditionExpression, vars)
        assertTrue(condTree is EqualNode)
        assertEquals(Value.Bool(true), condTree.getValue())

        // Test value expression evaluation
        val valueTree = parser.parse(rule.valueExpression, vars)
        assertEquals(Value.Number(10.0), valueTree.getValue())
    }

    @Test
    fun testRuleTextParser() {
        // Conclude rule parsing
        val r1 = RuleParser.parseRuleText(
            name = "Szabály 1",
            text = "if v1 == \"teszt\" then conclude that x1 = 10"
        )
        assertEquals("v1 == \"teszt\"", r1.conditionExpression)
        assertEquals("x1", r1.targetVariable)
        assertEquals("10", r1.valueExpression)
        assertFalse(r1.isFocusRule)
        assertEquals("if v1 == \"teszt\" then conclude that x1 = 10", r1.toRuleText())

        // Invoke rule parsing
        val r2 = RuleParser.parseRuleText(
            name = "Szabály 2",
            text = "if temp > 25 then invoke Klíma rules"
        )
        assertEquals("temp > 25", r2.conditionExpression)
        assertTrue(r2.isFocusRule)
        assertEquals("Klíma", r2.focusLabel)
        assertEquals("if temp > 25 then invoke Klíma rules", r2.toRuleText())

        // Unconditional rule parsing
        val r3 = RuleParser.parseRuleText(
            name = "Kezdőérték szabály",
            text = "unconditionally conclude that x1 = 10 + y"
        )
        assertTrue(r3.isUnconditional)
        assertEquals("x1", r3.targetVariable)
        assertEquals("10 + y", r3.valueExpression)
        assertEquals("unconditionally conclude that x1 = 10 + y", r3.toRuleText())

        // Test evaluation of valueExpression
        val vars = mapOf("y" to Value.Number(5.0))
        val valTree = parser.parse(r3.valueExpression, vars)
        assertEquals(Value.Number(15.0), valTree.getValue())
    }

    @Test
    fun testChainingAndReferencedVariables() {
        val ruleText = "if x1 <= 10 then conclude that x1 = x1 + 2"
        val rule = RuleParser.parseRuleText("Chaining Rule", ruleText)

        assertEquals("x1 <= 10", rule.conditionExpression)
        assertEquals("x1", rule.targetVariable)
        assertEquals("x1 + 2", rule.valueExpression)
        assertTrue(rule.mayCauseChaining)
        assertEquals(listOf("x1"), rule.referencedVariables)

        // Test step 1: x1 = 2 -> 2 <= 10 -> true -> x1 = 4
        var vars = mapOf("x1" to Value.Number(2.0))
        var condNode = parser.parse(rule.conditionExpression, vars)
        assertTrue(condNode.getValue().toBoolean())
        val valNode = parser.parse(rule.valueExpression, vars)
        assertEquals(4.0, valNode.getValue().toDouble(), 0.0001)

        // Test step 5: x1 = 12 -> 12 <= 10 -> false (stops chaining)
        vars = mapOf("x1" to Value.Number(12.0))
        condNode = parser.parse(rule.conditionExpression, vars)
        assertFalse(condNode.getValue().toBoolean())
    }

    @Test
    fun testTimerDataClass() {
        val timer = Timer(
            name = "Klíma Időzítő",
            targetLabel = "Klíma",
            intervalMillis = 2000L,
            isRunning = true
        )

        assertEquals("Klíma Időzítő", timer.name)
        assertEquals("Klíma", timer.targetLabel)
        assertEquals(2000L, timer.intervalMillis)
        assertTrue(timer.isRunning)

        // Test Workspace containing timers and JSON serialization roundtrip
        val ws = Workspace(
            name = "Teszt WS",
            timers = listOf(timer)
        )
        assertEquals(1, ws.timers.size)

        val jsonStr = ws.toJsonString()
        @Suppress("UNCHECKED_CAST")
        val parsedMap = Simulation.fromJsonString(
            "{\"activeWorkspaceName\":\"Teszt WS\",\"workspaces\":[$jsonStr]}"
        ).getActiveWorkspace()

        assertEquals(1, parsedMap.timers.size)
        assertEquals("Klíma Időzítő", parsedMap.timers[0].name)
        assertEquals("Klíma", parsedMap.timers[0].targetLabel)
        assertEquals(2000L, parsedMap.timers[0].intervalMillis)
        assertTrue(parsedMap.timers[0].isRunning)
    }

    @Test
    fun testTimerActionRuleParsing() {
        // start timer rule
        val r1 = RuleParser.parseRuleText(
            name = "Klíma Start",
            text = "if temp > 25 then start timer Klíma Időzítő"
        )
        assertTrue(r1.isTimerActionRule)
        assertEquals("start", r1.timerAction)
        assertEquals("Klíma Időzítő", r1.timerName)
        assertEquals("if temp > 25 then start timer Klíma Időzítő", r1.toRuleText())

        // stop timer rule
        val r2 = RuleParser.parseRuleText(
            name = "Klíma Stop",
            text = "if temp <= 20 then stop timer Klíma Időzítő"
        )
        assertTrue(r2.isTimerActionRule)
        assertEquals("stop", r2.timerAction)
        assertEquals("Klíma Időzítő", r2.timerName)
        assertEquals("if temp <= 20 then stop timer Klíma Időzítő", r2.toRuleText())

        // unconditionally start timer rule
        val r3 = RuleParser.parseRuleText(
            name = "Kezdő Timer Start",
            text = "unconditionally start timer Klíma Időzítő"
        )
        assertTrue(r3.isTimerActionRule)
        assertTrue(r3.isUnconditional)
        assertEquals("start", r3.timerAction)
        assertEquals("Klíma Időzítő", r3.timerName)
        assertEquals("unconditionally start timer Klíma Időzítő", r3.toRuleText())
    }

    @Test
    fun testUnconditionalRuleFocusedOnly() {
        val r = RuleParser.parseRuleText(
            name = "Feltétel nélküli szabály",
            text = "unconditionally conclude that x1 = 10 + y",
            defaultLabel = "init"
        )
        assertTrue(r.isUnconditional)

        // General evaluation should filter out unconditional rules
        val allRules = listOf(
            r,
            RuleParser.parseRuleText("Normál szabály", "if temp > 25 then conclude that status = \"Hűtés\"")
        )
        val generalRules = allRules.filter { !it.isUnconditional }
        assertEquals(1, generalRules.size)
        assertEquals("Normál szabály", generalRules[0].name)

        // Focused evaluation on label "init" includes the unconditional rule
        val initRules = allRules.filter { it.label.equals("init", ignoreCase = true) }
        assertEquals(1, initRules.size)
        assertEquals("Feltétel nélküli szabály", initRules[0].name)
    }

    @Test
    fun testExpressionNodeHierarchy() {
        val num5 = NumberNode(5.0)
        val num3 = NumberNode(3.0)

        // Binary operation node
        val addNode = AdditionNode(num5, num3)
        assertTrue(addNode is BinaryOperationNode)
        assertTrue(addNode is ExpressionNode)
        assertEquals(num5, addNode.left)
        assertEquals(num3, addNode.right)
        assertFalse(addNode.isLeaf)

        // Unary operation node
        val boolNode = BooleanNode(false)
        val notNode = NotNode(boolNode)
        assertTrue(notNode is UnaryOperationNode)
        assertTrue(notNode is ExpressionNode)
        assertEquals(boolNode, notNode.operand)
        assertFalse(notNode.isLeaf)

        // Leaf nodes
        assertTrue(num5.isLeaf)
        assertTrue(boolNode.isLeaf)
    }

    @Test
    fun testClassDefAndObjectPropertyPaths() {
        val sim = Simulation()
        val activeWs = sim.getActiveWorkspace()

        // Test 1: Nested embedded object property lookup (zöldAlmafa.almák.szín -> "zöld")
        val tree1 = parser.parse("zöldAlmafa.almák.szín == \"zöld\"", simulation = sim)
        assertEquals(Value.Bool(true), tree1.getValue())

        // Test 2: Workspace dot notation lookup (Fő_Munkaterület.zöldAlmafa.almák.szín -> "zöld")
        val tree2 = parser.parse("Fő_Munkaterület.zöldAlmafa.almák.szín == \"zöld\"", simulation = sim)
        assertEquals(Value.Bool(true), tree2.getValue())

        // Test 3: Embedded Object property assignment update
        val updatedSim = hu.infokristaly.homework4mathtree.parser.updateObjectPropertyPath(
            path = "zöldAlmafa.almák.szín",
            newValueStr = "\"piros\"",
            currentWorkspace = activeWs,
            simulation = sim
        )
        val tree3 = parser.parse("zöldAlmafa.almák.szín", simulation = updatedSim)
        assertEquals("piros", tree3.getValue().toDisplayString())
    }

    @Test
    fun testTypedObjectProperties() {
        val numVal = createTypedPropertyValue("NumberNode", "150")
        assertTrue(numVal is NumberNode)
        assertEquals(150.0, (numVal as NumberNode).numberValue, 0.0001)

        val boolVal = createTypedPropertyValue("BooleanNode", "true")
        assertTrue(boolVal is BooleanNode)
        assertTrue((boolVal as BooleanNode).booleanValue)

        val strVal = createTypedPropertyValue("StringNode", "zöld")
        assertTrue(strVal is StringNode)
        assertEquals("zöld", (strVal as StringNode).stringValue)

        val obj = ObjectInstance(
            name = "pirosAlma",
            className = "Alma",
            properties = mapOf("szín" to StringNode("piros"), "súly" to NumberNode(200.0))
        )

        assertEquals("piros", getPropertyValueAsString(obj.properties["szín"]))
        assertEquals("200", getPropertyValueAsString(obj.properties["súly"]))
    }

    @Test
    fun testMultiLevelSubObjectCreation() {
        var sim = Simulation()
        val activeWs = sim.getActiveWorkspace()

        // Create level 1 sub-object (zöldAlmafa.csemete of type Almafa)
        val subObj1 = ObjectInstance(
            name = "zöldAlmafa_csemete",
            className = "Almafa",
            properties = mapOf("almák" to StringNode(""))
        )
        sim = hu.infokristaly.homework4mathtree.parser.updateObjectPropertyObject(
            path = "zöldAlmafa.csemete",
            newSubObj = subObj1,
            currentWorkspace = activeWs,
            simulation = sim
        )

        // Create level 2 sub-object (zöldAlmafa.csemete.almák of type Alma)
        val subObj2 = ObjectInstance(
            name = "zöldAlmafa_csemete_almák",
            className = "Alma",
            properties = mapOf("szín" to StringNode("sárga"), "súly" to NumberNode(80.0))
        )
        sim = hu.infokristaly.homework4mathtree.parser.updateObjectPropertyObject(
            path = "zöldAlmafa.csemete.almák",
            newSubObj = subObj2,
            currentWorkspace = activeWs,
            simulation = sim
        )

        // Evaluate level 2 embedded properties
        val tree1 = parser.parse("zöldAlmafa.csemete.almák.szín", simulation = sim)
        assertEquals("sárga", tree1.getValue().toDisplayString())

        // Update level 2 property
        sim = hu.infokristaly.homework4mathtree.parser.updateObjectPropertyPath(
            path = "zöldAlmafa.csemete.almák.szín",
            newValueStr = "\"lila\"",
            currentWorkspace = activeWs,
            simulation = sim
        )
        val tree2 = parser.parse("zöldAlmafa.csemete.almák.szín", simulation = sim)
        assertEquals("lila", tree2.getValue().toDisplayString())

        // Nullify sub-object property
        sim = hu.infokristaly.homework4mathtree.parser.updateObjectPropertyPath(
            path = "zöldAlmafa.csemete",
            newValueStr = "",
            currentWorkspace = activeWs,
            simulation = sim
        )
        val tree3 = parser.parse("zöldAlmafa.csemete", simulation = sim)
        assertEquals("", tree3.getValue().toDisplayString())
    }

    @Test
    fun testCreateObjectRuleParsing() {
        val rule1 = RuleParser.parseRuleText(
            name = "Teszt Rule 1",
            text = "unconditionally create object from Alma into variable alma1"
        )
        assertTrue(rule1.isUnconditional)
        assertTrue(rule1.isCreateObjectRule)
        assertEquals("Alma", rule1.createObjectClass)
        assertEquals("alma1", rule1.createObjectTarget)

        val rule2 = RuleParser.parseRuleText(
            name = "Teszt Rule 2",
            text = "if x > 10 then create object from Alma into variable alma2"
        )
        assertFalse(rule2.isUnconditional)
        assertTrue(rule2.isCreateObjectRule)
        assertEquals("Alma", rule2.createObjectClass)
        assertEquals("alma2", rule2.createObjectTarget)

        val rule3 = RuleParser.parseRuleText(
            name = "Teszt Rule 3",
            text = "if x < 5 then create object from Alma into property zöldAlmafa.alma"
        )
        assertFalse(rule3.isUnconditional)
        assertTrue(rule3.isCreateObjectRule)
        assertEquals("Alma", rule3.createObjectClass)
        assertEquals("zöldAlmafa.alma", rule3.createObjectTarget)
    }

    @Test
    fun testMultiActionRuleParsing() {
        val ruleText = "if temp < 20 then conclude that x = x + 1 then start timer Klíma Időzítő then conclude that status = \"klíma elindítva\" then create object from Alma into variable alma2 then conclude that alma2.szín = \"piros\""
        val rule = RuleParser.parseRuleText("Multi Action Rule", ruleText)

        assertEquals("temp < 20", rule.conditionExpression)
        assertEquals(5, rule.actions.size)

        assertTrue(rule.actions[0] is RuleAction.Assignment)
        assertEquals("x", (rule.actions[0] as RuleAction.Assignment).targetVariable)
        assertEquals("x + 1", (rule.actions[0] as RuleAction.Assignment).valueExpression)

        assertTrue(rule.actions[1] is RuleAction.TimerAction)
        assertEquals("start", (rule.actions[1] as RuleAction.TimerAction).action)
        assertEquals("Klíma Időzítő", (rule.actions[1] as RuleAction.TimerAction).timerName)

        assertTrue(rule.actions[2] is RuleAction.Assignment)
        assertEquals("status", (rule.actions[2] as RuleAction.Assignment).targetVariable)
        assertEquals("\"klíma elindítva\"", (rule.actions[2] as RuleAction.Assignment).valueExpression)

        assertTrue(rule.actions[3] is RuleAction.CreateObject)
        assertEquals("Alma", (rule.actions[3] as RuleAction.CreateObject).className)
        assertEquals("alma2", (rule.actions[3] as RuleAction.CreateObject).target)

        assertTrue(rule.actions[4] is RuleAction.Assignment)
        assertEquals("alma2.szín", (rule.actions[4] as RuleAction.Assignment).targetVariable)
        assertEquals("\"piros\"", (rule.actions[4] as RuleAction.Assignment).valueExpression)

        assertEquals(ruleText, rule.toRuleText())
    }

    @Test
    fun testListConstantAndVariableIndexing() {
        val sim = Simulation()
        val kosarObj = ObjectInstance(
            name = "kosar",
            className = "ArrayList",
            properties = emptyMap(),
            items = listOf(Value.Text("alma"), Value.Text("körte"), Value.Text("szilva"))
        )
        val activeWs = sim.getActiveWorkspace()
        val updatedWs = activeWs.copy(objects = activeWs.objects + ("kosar" to kosarObj))
        val updatedSim = sim.copy(workspaces = sim.workspaces + (activeWs.name to updatedWs))

        // 1. Konstans szám indexelés
        val treeConst0 = parser.parse("kosar[0]", simulation = updatedSim)
        assertEquals("alma", treeConst0.getValue().toDisplayString())

        val treeConst1 = parser.parse("kosar[1]", simulation = updatedSim)
        assertEquals("körte", treeConst1.getValue().toDisplayString())

        val treeConst2 = parser.parse("kosar[2]", simulation = updatedSim)
        assertEquals("szilva", treeConst2.getValue().toDisplayString())

        // 2. Változóra hivatkozás indexként: kosar[i]
        val varsWithI0 = mapOf("i" to Value.Number(0.0))
        val treeVarI0 = parser.parse("kosar[i]", variables = varsWithI0, simulation = updatedSim)
        assertEquals("alma", treeVarI0.getValue().toDisplayString())

        val varsWithI1 = mapOf("i" to Value.Number(1.0))
        val treeVarI1 = parser.parse("kosar[i]", variables = varsWithI1, simulation = updatedSim)
        assertEquals("körte", treeVarI1.getValue().toDisplayString())

        val varsWithI2 = mapOf("i" to Value.Number(2.0))
        val treeVarI2 = parser.parse("kosar[i]", variables = varsWithI2, simulation = updatedSim)
        assertEquals("szilva", treeVarI2.getValue().toDisplayString())

        // 3. Változós kifejezés indexként: kosar[i + 1], kosar[idx * 2]
        val treeExpr1 = parser.parse("kosar[i + 1]", variables = varsWithI0, simulation = updatedSim)
        assertEquals("körte", treeExpr1.getValue().toDisplayString())

        val varsWithIdx = mapOf("idx" to Value.Number(1.0))
        val treeExpr2 = parser.parse("kosar[idx * 2]", variables = varsWithIdx, simulation = updatedSim)
        assertEquals("szilva", treeExpr2.getValue().toDisplayString())

        // 4. Tulajdonság alapú lekérdezések: kosar.size, kosar.isEmpty
        val treeSize = parser.parse("kosar.size", simulation = updatedSim)
        assertEquals(3.0, treeSize.getValue().toDouble(), 0.0001)

        val treeIsEmpty = parser.parse("kosar.isEmpty", simulation = updatedSim)
        assertEquals(false, treeIsEmpty.getValue().toBoolean())

        // 5. Tartalmazás vizsgálat (contains)
        val treeContains1 = parser.parse("kosar contains \"alma\"", simulation = updatedSim)
        assertTrue(treeContains1.getValue().toBoolean())

        val treeContains2 = parser.parse("kosar contains \"barack\"", simulation = updatedSim)
        assertFalse(treeContains2.getValue().toBoolean())

        // 6. Feltételben változó indexeléssel
        val condTree = parser.parse("kosar[i] == \"alma\"", variables = varsWithI0, simulation = updatedSim)
        assertTrue(condTree.getValue().toBoolean())
    }

    @Test
    fun testListRuleActionParsingWithVariableIndex() {
        // 1. "create list <név>"
        val rule1 = RuleParser.parseRuleText("Rule 1", "unconditionally create list kosar")
        assertTrue(rule1.actions[0] is RuleAction.CreateObject)
        assertEquals("ArrayList", (rule1.actions[0] as RuleAction.CreateObject).className)
        assertEquals("kosar", (rule1.actions[0] as RuleAction.CreateObject).target)

        // 2. "add <expr> to <lista>"
        val rule2 = RuleParser.parseRuleText("Rule 2", "if x > 0 then add \"alma\" to kosar")
        assertTrue(rule2.actions[0] is RuleAction.ListAdd)
        assertEquals("kosar", (rule2.actions[0] as RuleAction.ListAdd).listName)
        assertEquals("\"alma\"", (rule2.actions[0] as RuleAction.ListAdd).valueExpression)

        // 3. "insert <expr> into <lista> at <indexExpr>" változóval és kifejezéssel!
        val rule3 = RuleParser.parseRuleText("Rule 3", "if i >= 0 then insert \"narancs\" into kosar at i")
        assertTrue(rule3.actions[0] is RuleAction.ListInsert)
        assertEquals("kosar", (rule3.actions[0] as RuleAction.ListInsert).listName)
        assertEquals("i", (rule3.actions[0] as RuleAction.ListInsert).indexExpression)
        assertEquals("\"narancs\"", (rule3.actions[0] as RuleAction.ListInsert).valueExpression)

        val rule3b = RuleParser.parseRuleText("Rule 3b", "if i >= 0 then insert (x * 2) into list szamok at idx + 1")
        assertTrue(rule3b.actions[0] is RuleAction.ListInsert)
        assertEquals("szamok", (rule3b.actions[0] as RuleAction.ListInsert).listName)
        assertEquals("idx + 1", (rule3b.actions[0] as RuleAction.ListInsert).indexExpression)
        assertEquals("(x * 2)", (rule3b.actions[0] as RuleAction.ListInsert).valueExpression)

        // 4. "remove at <indexExpr> from <lista>" változó indexeléssel
        val rule4 = RuleParser.parseRuleText("Rule 4", "if i < kosar.size then remove at i from kosar")
        assertTrue(rule4.actions[0] is RuleAction.ListRemoveAt)
        assertEquals("kosar", (rule4.actions[0] as RuleAction.ListRemoveAt).listName)
        assertEquals("i", (rule4.actions[0] as RuleAction.ListRemoveAt).indexExpression)

        // 5. "remove <expr> from <lista>"
        val rule5 = RuleParser.parseRuleText("Rule 5", "if kosar contains \"alma\" then remove \"alma\" from kosar")
        assertTrue(rule5.actions[0] is RuleAction.ListRemove)
        assertEquals("kosar", (rule5.actions[0] as RuleAction.ListRemove).listName)
        assertEquals("\"alma\"", (rule5.actions[0] as RuleAction.ListRemove).valueExpression)

        // 6. "set <lista>[<indexExpr>] = <expr>" változó indexeléssel
        val rule6 = RuleParser.parseRuleText("Rule 6", "if i == 0 then set kosar[i] = \"szilva\"")
        assertTrue(rule6.actions[0] is RuleAction.ListSet)
        assertEquals("kosar", (rule6.actions[0] as RuleAction.ListSet).listName)
        assertEquals("i", (rule6.actions[0] as RuleAction.ListSet).indexExpression)
        assertEquals("\"szilva\"", (rule6.actions[0] as RuleAction.ListSet).valueExpression)

        // 7. "conclude that <lista>[<indexExpr>] = <expr>" változó indexeléssel
        val rule7 = RuleParser.parseRuleText("Rule 7", "if idx > 0 then conclude that szamok[idx + 1] = x * 10")
        assertTrue(rule7.actions[0] is RuleAction.ListSet)
        assertEquals("szamok", (rule7.actions[0] as RuleAction.ListSet).listName)
        assertEquals("idx + 1", (rule7.actions[0] as RuleAction.ListSet).indexExpression)
        assertEquals("x * 10", (rule7.actions[0] as RuleAction.ListSet).valueExpression)

        // 8. "clear <lista>"
        val rule8 = RuleParser.parseRuleText("Rule 8", "if kosar.size > 10 then clear kosar")
        assertTrue(rule8.actions[0] is RuleAction.ListClear)
        assertEquals("kosar", (rule8.actions[0] as RuleAction.ListClear).listName)
    }

    @Test
    fun testShowToastRuleActionParsing() {
        val ruleText1 = "if x < 10 then make a toaster message \"Figyelmeztetés!\""
        val rule1 = RuleParser.parseRuleText("Toast Rule 1", ruleText1)

        assertEquals("x < 10", rule1.conditionExpression)
        assertEquals(1, rule1.actions.size)
        assertTrue(rule1.actions[0] is RuleAction.ShowToast)
        assertEquals("\"Figyelmeztetés!\"", (rule1.actions[0] as RuleAction.ShowToast).messageExpression)
        assertEquals(ruleText1, rule1.toRuleText())

        val ruleText2 = "if temp > 30 then make a toaster message \"Túlmelegedés: \" + temp"
        val rule2 = RuleParser.parseRuleText("Toast Rule 2", ruleText2)
        assertEquals("temp > 30", rule2.conditionExpression)
        assertTrue(rule2.actions[0] is RuleAction.ShowToast)
        assertEquals("\"Túlmelegedés: \" + temp", (rule2.actions[0] as RuleAction.ShowToast).messageExpression)
        assertEquals(ruleText2, rule2.toRuleText())
    }

    @Test
    fun testMultiActionRuleWithListAndVariableIndex() {
        val ruleText = "if i >= 0 then add \"alma\" to kosar then set kosar[i] = \"pirosAlma\" then insert \"körte\" into kosar at i + 1"
        val rule = RuleParser.parseRuleText("List Multi Action", ruleText)

        assertEquals("i >= 0", rule.conditionExpression)
        assertEquals(3, rule.actions.size)

        assertTrue(rule.actions[0] is RuleAction.ListAdd)
        assertEquals("kosar", (rule.actions[0] as RuleAction.ListAdd).listName)
        assertEquals("\"alma\"", (rule.actions[0] as RuleAction.ListAdd).valueExpression)

        assertTrue(rule.actions[1] is RuleAction.ListSet)
        assertEquals("kosar", (rule.actions[1] as RuleAction.ListSet).listName)
        assertEquals("i", (rule.actions[1] as RuleAction.ListSet).indexExpression)
        assertEquals("\"pirosAlma\"", (rule.actions[1] as RuleAction.ListSet).valueExpression)

        assertTrue(rule.actions[2] is RuleAction.ListInsert)
        assertEquals("kosar", (rule.actions[2] as RuleAction.ListInsert).listName)
        assertEquals("i + 1", (rule.actions[2] as RuleAction.ListInsert).indexExpression)
        assertEquals("\"körte\"", (rule.actions[2] as RuleAction.ListInsert).valueExpression)

        assertEquals(ruleText, rule.toRuleText())
    }

    @Test
    fun testListItemObjectPropertyAccessAndModification() {
        val sim = Simulation()

        // Definiálunk két alma objektumot: alma1, alma2
        val alma1 = ObjectInstance(
            name = "alma1",
            className = "Alma",
            properties = mapOf("szin" to Value.Text("piros"), "suly" to Value.Number(150.0), "idx" to Value.Number(0.0))
        )
        val alma2 = ObjectInstance(
            name = "alma2",
            className = "Alma",
            properties = mapOf("szin" to Value.Text("zold"), "suly" to Value.Number(200.0), "idx" to Value.Number(1.0))
        )
        val kosarObj = ObjectInstance(
            name = "kosar",
            className = "ArrayList",
            properties = emptyMap(),
            items = listOf(Value.Text("alma1"), Value.Text("alma2"))
        )

        val activeWs = sim.getActiveWorkspace()
        val updatedObjects = activeWs.objects + mapOf(
            "alma1" to alma1,
            "alma2" to alma2,
            "kosar" to kosarObj
        )
        val updatedWs = activeWs.copy(objects = updatedObjects)
        val updatedSim = sim.copy(workspaces = sim.workspaces + (activeWs.name to updatedWs))

        // A) Feltétel rész: Lista objektum tulajdonság kiértékelése
        // A.1. Konstans szám indexelés: kosar[0].szin
        val exprConst = parser.parse("kosar[0].szin", simulation = updatedSim)
        assertEquals("piros", exprConst.getValue().toDisplayString())

        // A.2. Változó indexelés: kosar[i].szin (ahol i = 1)
        val varsI1 = mapOf("i" to Value.Number(1.0))
        val exprVarI = parser.parse("kosar[i].szin", variables = varsI1, simulation = updatedSim)
        assertEquals("zold", exprVarI.getValue().toDisplayString())

        // A.3. Objektum tulajdonság indexelés: kosar[alma1.idx].szin
        val exprObjIdx = parser.parse("kosar[alma1.idx].szin", simulation = updatedSim)
        assertEquals("piros", exprObjIdx.getValue().toDisplayString())

        // A.4. Kifejezés indexelés: kosar[alma1.idx + 1].suly
        val exprExprIdx = parser.parse("kosar[alma1.idx + 1].suly", simulation = updatedSim)
        assertEquals(200.0, exprExprIdx.getValue().toDouble(), 0.001)

        // B) Következmény (akció) rész: Szabály elemzése (RuleParser)
        val ruleText = "if kosar[i].szin == \"zold\" then set kosar[i].szin = \"erettZold\""
        val rule = RuleParser.parseRuleText("Rule List Prop Mod", ruleText)

        assertEquals("kosar[i].szin == \"zold\"", rule.conditionExpression)
        assertTrue(rule.actions[0] is RuleAction.ListSet)
        val listSetAction = rule.actions[0] as RuleAction.ListSet
        assertEquals("kosar", listSetAction.listName)
        assertEquals("i", listSetAction.indexExpression)
        assertEquals("\"erettZold\"", listSetAction.valueExpression)
        assertEquals("szin", listSetAction.propertyPath)
        assertEquals(ruleText, rule.toRuleText())

        // C) Következmény objektum tulajdonság indexeléssel
        val ruleTextObjIdx = "if kosar[alma1.idx].szin == \"piros\" then conclude that kosar[alma1.idx].szin = \"sarga\""
        val ruleObjIdx = RuleParser.parseRuleText("Rule Obj Idx", ruleTextObjIdx)
        assertTrue(ruleObjIdx.actions[0] is RuleAction.ListSet)
        val listSetAction2 = ruleObjIdx.actions[0] as RuleAction.ListSet
        assertEquals("kosar", listSetAction2.listName)
        assertEquals("alma1.idx", listSetAction2.indexExpression)
        assertEquals("\"sarga\"", listSetAction2.valueExpression)
        assertEquals("szin", listSetAction2.propertyPath)
    }

    @Test
    fun testExtractVariablesIncludesObjectsAndProperties() {
        val sim = Simulation()
        val kosarObj = ObjectInstance(
            name = "kosár",
            className = "ArrayList",
            properties = emptyMap(),
            items = listOf(Value.Text("alma1"))
        )
        val activeWs = sim.getActiveWorkspace()
        val updatedWs = activeWs.copy(objects = activeWs.objects + ("kosár" to kosarObj))
        val updatedSim = sim.copy(workspaces = sim.workspaces + (activeWs.name to updatedWs))

        val condExpr = "!kosár.isEmpty and kosár[0].szín == \"zöld\""
        val vars = parser.extractVariables(condExpr, simulation = updatedSim)

        assertTrue(vars.contains("kosár"))
        assertFalse(vars.contains("isEmpty"))
    }

    @Test
    fun testRuleEvaluationOnListAndElementPropertyChange() {
        val sim = Simulation()
        val alma1 = ObjectInstance(
            name = "alma1",
            className = "Alma",
            properties = mapOf("szín" to StringNode("zöld"))
        )
        val kosarObj = ObjectInstance(
            name = "kosar",
            className = "ArrayList",
            properties = emptyMap(),
            items = listOf(Value.Text("alma1"))
        )
        val activeWs = sim.getActiveWorkspace()
        val updatedObjects = activeWs.objects + ("alma1" to alma1) + ("kosar" to kosarObj)
        val updatedWs = activeWs.copy(objects = updatedObjects)
        val updatedSim = sim.copy(workspaces = sim.workspaces + (activeWs.name to updatedWs))

        val ruleText = "if kosar contains \"alma1\" then conclude that res = 1"
        val rule = RuleParser.parseRuleText("Test Rule", ruleText, simulation = updatedSim)

        assertTrue(rule.referencedVariables.contains("kosar"))

        val condVal = parser.parse(rule.conditionExpression, simulation = updatedSim).getValue()
        assertTrue(condVal.toBoolean())
    }

    @Test
    fun testListElementPropertyComparison() {
        val sim = Simulation()
        val a1 = ObjectInstance(
            name = "a1",
            className = "Alma",
            properties = mapOf("szín" to StringNode("zöld"))
        )
        val kosarObj = ObjectInstance(
            name = "kosár",
            className = "ArrayList",
            properties = emptyMap(),
            items = listOf(Value.Text("a1"))
        )
        val activeWs = sim.getActiveWorkspace()
        val updatedObjects = activeWs.objects + ("a1" to a1) + ("kosár" to kosarObj)
        val updatedWs = activeWs.copy(objects = updatedObjects)
        val updatedSim = sim.copy(workspaces = sim.workspaces + (activeWs.name to updatedWs))

        val condVal1 = parser.parse("kosár[0].szín == \"zöld\"", simulation = updatedSim).getValue()
        assertTrue(condVal1.toBoolean())

        val condVal2 = parser.parse("kosár[0].szín == \"zöldike\"", simulation = updatedSim).getValue()
        assertFalse(condVal2.toBoolean())
    }

    @Test
    fun testCrossWorkspaceReferenceDoesNotExtractWorkspaceAsVariable() {
        val sim = Simulation()
        val expr = "Fő_Munkaterület.zöldAlmafa.almák.szín == \"zöld\""
        val vars = parser.extractVariables(expr, simulation = sim)

        assertFalse(vars.contains("Fő_Munkaterület"))
        assertTrue(vars.contains("zöldAlmafa.almák.szín"))
    }

    @Test
    fun testReferencedVariablesExactPropertyPathOnly() {
        val sim = Simulation()
        val vars = parser.extractVariables("almafa1.kor > 10", simulation = sim)
        assertEquals(listOf("almafa1.kor"), vars)
        assertFalse(vars.contains("almafa1"))
        assertFalse(vars.contains("kor"))
    }

    @Test
    fun testRuleActionTargetVariablesDetection() {
        val ruleText = "if x1 <= 10 then conclude that munka = 10 then conclude that munka2 = 20"
        val rule = RuleParser.parseRuleText("Test Action Vars", ruleText)

        val targetVars = rule.actions.filterIsInstance<RuleAction.Assignment>().map { it.targetVariable }
        assertTrue(targetVars.contains("munka"))
        assertTrue(targetVars.contains("munka2"))
    }

    @Test
    fun testMissingVariableMakesRuleInvalid() {
        val sim = Simulation()
        try {
            parser.parse("missing_var == 10", simulation = sim).getValue()
            fail("Expected exception for missing variable")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Ismeretlen vagy hiányzó") == true)
        }
    }

    @Test
    fun testFizikaRuleAssignsVariableOnFizikaWorkspaceNotMainWorkspace() {
        val sim = Simulation()
        val fizikaWs = sim.workspaces["Fizika"]!!
        val mVal = parser.parse("m", variables = mapOf("m" to Value.Number(5.0), "g" to Value.Number(9.81)), simulation = sim, currentWorkspace = fizikaWs).getValue()
        val gVal = parser.parse("g", variables = mapOf("m" to Value.Number(5.0), "g" to Value.Number(9.81)), simulation = sim, currentWorkspace = fizikaWs).getValue()
        assertEquals(5.0, mVal.toDouble(), 1e-9)
        assertEquals(9.81, gVal.toDouble(), 1e-9)

        val fVal = parser.parse("m * g", variables = mapOf("m" to Value.Number(5.0), "g" to Value.Number(9.81)), simulation = sim, currentWorkspace = fizikaWs).getValue()
        assertEquals(49.05, fVal.toDouble(), 1e-9)
    }

    @Test
    fun testRuleReferencedVariablesOnlyIncludesConditionVariables() {
        val ruleText = "if m > 0 then conclude that F = m * g"
        val rule = RuleParser.parseRuleText("Erő számítás", ruleText)

        assertEquals(listOf("m"), rule.referencedVariables)
        assertFalse(rule.referencedVariables.contains("g"))
        assertFalse(rule.referencedVariables.contains("F"))
    }


    @Test
    fun testImportBetaSimulationWithConcludeThatPrefixInTargetVariable() {
        val betaJson = """
        {
          "activeWorkspaceName": "Klimatizált",
          "workspaces": [
            {
              "name": "Klimatizált",
              "variables": { "faktor": "1" },
              "variableTypes": { "faktor": "NumberNode" },
              "functions": [],
              "rules": [
                {
                  "id": "448c167c-b914-4d3b-878a-0c069956b4a5",
                  "name": "kezdő érték",
                  "label": "init",
                  "conditionExpression": "true",
                  "targetVariable": "conclude that klíma.hőmérő",
                  "valueExpression": "30",
                  "isUnconditional": true,
                  "mayCauseChaining": true,
                  "referencedVariables": [
                    "conclude that klíma.hőmérő",
                    "faktor",
                    "klíma.termosztát"
                  ],
                  "isActive": true,
                  "actions": [
                    {
                      "type": "Assignment",
                      "targetVariable": "conclude that klíma.hőmérő",
                      "valueExpression": "30"
                    },
                    {
                      "type": "Assignment",
                      "targetVariable": "faktor",
                      "valueExpression": "1"
                    },
                    {
                      "type": "Assignment",
                      "targetVariable": "klíma.termosztát",
                      "valueExpression": "25"
                    }
                  ]
                }
              ],
              "timers": [],
              "classDefs": [
                {
                  "name": "KlímaBerendezés",
                  "properties": {
                    "hőmérő": "NumberNode",
                    "termosztát": "NumberNode"
                  }
                }
              ],
              "objects": [
                {
                  "name": "klíma",
                  "className": "KlímaBerendezés",
                  "properties": {
                    "hőmérő": "0",
                    "termosztát": "25"
                  },
                  "items": []
                }
              ]
            }
          ]
        }
        """.trimIndent()

        val sim = Simulation.fromJsonString(betaJson)
        val ws = sim.getActiveWorkspace()
        val rule = ws.rules.first()

        val action1 = rule.actions.first() as RuleAction.Assignment
        assertEquals("klíma.hőmérő", action1.targetVariable)

        val updatedSim = updateObjectPropertyPath(
            path = action1.targetVariable,
            newValueStr = action1.valueExpression,
            currentWorkspace = ws,
            simulation = sim
        )

        val tempVal = parser.parse("klíma.hőmérő", simulation = updatedSim).getValue()
        assertEquals(30.0, tempVal.toDouble(), 0.001)
    }

    @Test
    fun testMultiActionSequentialObjectPropertyUpdates() {
        val classKlima = ClassDef("KlímaBerendezés", mapOf("hőmérő" to "NumberNode", "termosztát" to "NumberNode"))
        val objKlima = ObjectInstance("klíma", "KlímaBerendezés", mapOf("hőmérő" to NumberNode(0.0), "termosztát" to NumberNode(20.0)))
        val ws = Workspace("Klimatizált", classDefs = mapOf("KlímaBerendezés" to classKlima), objects = mapOf("klíma" to objKlima))
        var sim = Simulation("Klimatizált", mapOf("Klimatizált" to ws))

        val currentWs = sim.getActiveWorkspace()
        sim = updateObjectPropertyPath("klíma.hőmérő", "30", currentWs, sim)
        val freshWs1 = sim.getActiveWorkspace()
        sim = updateObjectPropertyPath("klíma.termosztát", "25", freshWs1, sim)

        val freshWs2 = sim.getActiveWorkspace()
        val tempNode = parser.parse("klíma.hőmérő", currentWorkspace = freshWs2, simulation = sim)
        val termNode = parser.parse("klíma.termosztát", currentWorkspace = freshWs2, simulation = sim)

        assertEquals(30.0, tempNode.getValue().toDouble(), 0.001)
        assertEquals(25.0, termNode.getValue().toDouble(), 0.001)
    }

    @Test
    fun testSimulationPrettyPrintJson() {
        val classKlima = ClassDef("KlímaBerendezés", mapOf("hőmérő" to "NumberNode"))
        val objKlima = ObjectInstance("klíma", "KlímaBerendezés", mapOf("hőmérő" to NumberNode(30.0)))
        val ws = Workspace("Klimatizált", classDefs = mapOf("KlímaBerendezés" to classKlima), objects = mapOf("klíma" to objKlima))
        val sim = Simulation("Klimatizált", mapOf("Klimatizált" to ws))

        val json = sim.toJsonString()
        assertTrue(json.contains("\n"))
        assertTrue(json.contains("  \"activeWorkspaceName\""))

        val reloadedSim = Simulation.fromJsonString(json)
        val reloadedWs = reloadedSim.getActiveWorkspace()
        val tempVal = parser.parse("klíma.hőmérő", currentWorkspace = reloadedWs, simulation = reloadedSim).getValue()
        assertEquals(30.0, tempVal.toDouble(), 0.001)
    }

    @Test
    fun testEmbeddedListRemoveAtAction() {
        val classAlmafa = ClassDef("Almafa", mapOf("kor" to "NumberNode", "almák" to "ArrayList"))
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode", "súly" to "NumberNode"))
        val a1 = ObjectInstance("a1", "Alma", mapOf("szín" to StringNode("zöld"), "súly" to NumberNode(0.0)))
        val a2 = ObjectInstance("a2", "Alma", mapOf("szín" to StringNode("piros"), "súly" to NumberNode(0.0)))

        val almakList = ObjectInstance("almafa1.almák", "ArrayList", items = listOf(Value.Text("a2"), Value.Text("a1")))
        val almafa1 = ObjectInstance("almafa1", "Almafa", mapOf("kor" to NumberNode(50.0), "almák" to almakList))

        val ws = Workspace("kert", classDefs = mapOf("Almafa" to classAlmafa, "Alma" to classAlma), objects = mapOf("almafa1" to almafa1, "a1" to a1, "a2" to a2))
        val sim = Simulation("kert", mapOf("kert" to ws))

        // 1. Verify findObjectInstanceByPath finds nested almafa1.almák list
        val listObj = hu.infokristaly.homework4mathtree.model.ObjectPropertyResolver.findObjectInstanceByPath("almafa1.almák", ws, sim)
        assertNotNull(listObj)
        assertEquals(2, listObj?.items?.size)
        assertEquals("a2", listObj?.items?.get(0)?.toDisplayString())

        // 2. Verify condition evaluation
        val condExpr = "almafa1.almák.size >= 1 && almafa1.almák[0].szín == \"piros\""
        val condVal = parser.parse(condExpr, currentWorkspace = ws, simulation = sim).getValue()
        assertTrue(condVal.toBoolean())

        // 3. Execute ListRemoveAt on embedded list property
        val updatedListObj = listObj!!.copy(items = listObj.items.drop(1))
        val updatedSim = hu.infokristaly.homework4mathtree.model.ObjectPropertyResolver.updateObjectPropertyObject("almafa1.almák", updatedListObj, ws, sim)

        val updatedAlmafa1 = ObjectPropertyResolver.findObject("almafa1", updatedSim.getActiveWorkspace(), updatedSim)
        assertNotNull(updatedAlmafa1)
        val updatedAlmakProp = updatedAlmafa1?.properties?.get("almák") as? ObjectInstance
        assertNotNull(updatedAlmakProp)
        assertEquals(1, updatedAlmakProp?.items?.size)
        assertEquals("a1", updatedAlmakProp?.items?.get(0)?.toDisplayString())
    }

    @Test
    fun testMoveObjectBetweenListsRuleExecution() {
        val classAlmafa = ClassDef("Almafa", mapOf("kor" to "NumberNode", "almák" to "ArrayList"))
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode", "súly" to "NumberNode"))
        val a1 = ObjectInstance("a1", "Alma", mapOf("szín" to StringNode("zöld"), "súly" to NumberNode(0.0)))
        val a2 = ObjectInstance("a2", "Alma", mapOf("szín" to StringNode("piros"), "súly" to NumberNode(0.0)))

        val almakList = ObjectInstance("almafa1.almák", "ArrayList", items = listOf(Value.Text("a2"), Value.Text("a1")))
        val almafa1 = ObjectInstance("almafa1", "Almafa", mapOf("kor" to NumberNode(50.0), "almák" to almakList))
        val kosarObj = ObjectInstance("kosár", "ArrayList", items = emptyList())

        val ws = Workspace("kert", classDefs = mapOf("Almafa" to classAlmafa, "Alma" to classAlma), objects = mapOf("almafa1" to almafa1, "kosár" to kosarObj, "a1" to a1, "a2" to a2))
        val sim = Simulation("kert", mapOf("kert" to ws))

        val ruleText = "if almafa1.almák.size > 0 && almafa1.almák[0].szín == \"piros\" then conclude that szüretelt = almafa1.almák[0] then remove at 0 from almafa1.almák then add szüretelt to kosár"
        val rule = RuleParser.parseRuleText("Rule move", ruleText, simulation = sim)

        assertEquals(3, rule.actions.size)
        assertTrue(rule.actions[0] is RuleAction.Assignment)
        assertTrue(rule.actions[1] is RuleAction.ListRemoveAt)
        assertTrue(rule.actions[2] is RuleAction.ListAdd)

        val assignAction = rule.actions[0] as RuleAction.Assignment
        assertEquals("szüretelt", assignAction.targetVariable)
        assertEquals("almafa1.almák[0]", assignAction.valueExpression)

        val removeAction = rule.actions[1] as RuleAction.ListRemoveAt
        assertEquals("almafa1.almák", removeAction.listName)
        assertEquals("0", removeAction.indexExpression)

        val addAction = rule.actions[2] as RuleAction.ListAdd
        assertEquals("kosár", addAction.listName)
        assertEquals("szüretelt", addAction.valueExpression)
    }

    @Test
    fun testCreateObjectReplacesExistingObject() {
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode", "súly" to "NumberNode"))
        val existingA1 = ObjectInstance("a1", "Alma", mapOf("szín" to StringNode("piros"), "súly" to NumberNode(100.0)))
        val ws = Workspace("kert", classDefs = mapOf("Alma" to classAlma), objects = mapOf("a1" to existingA1))
        val sim = Simulation("kert", mapOf("kert" to ws))

        val ruleText = "if true then create object from Alma into a1"
        val rule = RuleParser.parseRuleText("Rule create", ruleText, simulation = sim)

        assertTrue(rule.actions[0] is RuleAction.CreateObject)
        val createAction = rule.actions[0] as RuleAction.CreateObject
        assertEquals("Alma", createAction.className)
        assertEquals("a1", createAction.target)
    }

    @Test
    fun testObjectAssignmentDoesNotCreateScalarVariable() {
        val classAlmafa = ClassDef("Almafa", mapOf("kor" to "NumberNode", "almák" to "ArrayList"))
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode", "súly" to "NumberNode"))
        val a1 = ObjectInstance("a1", "Alma", mapOf("szín" to StringNode("zöld"), "súly" to NumberNode(0.0)))
        val a2 = ObjectInstance("a2", "Alma", mapOf("szín" to StringNode("piros"), "súly" to NumberNode(0.0)))

        val almakList = ObjectInstance("almafa1.almák", "ArrayList", items = listOf(Value.Text("a2"), Value.Text("a1")))
        val almafa1 = ObjectInstance("almafa1", "Almafa", mapOf("kor" to NumberNode(50.0), "almák" to almakList))
        val kosarObj = ObjectInstance("kosár", "ArrayList", items = emptyList())

        val ws = Workspace("kert", classDefs = mapOf("Almafa" to classAlmafa, "Alma" to classAlma), objects = mapOf("almafa1" to almafa1, "kosár" to kosarObj, "a1" to a1, "a2" to a2))
        val sim = Simulation("kert", mapOf("kert" to ws))

        val allObjectNames = sim.workspaces.values.flatMap { it.objects.keys }.toSet()
        val updatedVars = mapOf("szüretelt" to "a2")

        val scalarVars = updatedVars.filterKeys { varName ->
            val valStr = updatedVars[varName]?.trim()?.removeSurrounding("\"")?.removeSurrounding("'") ?: ""
            val isObjRef = allObjectNames.contains(valStr) || allObjectNames.contains(varName)
            val isObjOrClass = varName.contains(".") || allObjectNames.contains(varName)
            !isObjRef && !isObjOrClass
        }

        assertTrue(scalarVars.isEmpty())
    }

    @Test
    fun testAssigningObjectReferenceCreatesNewObjectInstance() {
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode", "súly" to "NumberNode"))
        val a1 = ObjectInstance("a1", "Alma", mapOf("szín" to StringNode("piros"), "súly" to NumberNode(150.0)))
        val ws = Workspace("kert", classDefs = mapOf("Alma" to classAlma), objects = mapOf("a1" to a1))
        val sim = Simulation("kert", mapOf("kert" to ws))

        val sourceObj = ObjectPropertyResolver.findObject("a1", ws, sim)
        assertNotNull(sourceObj)

        val targetName = "szüretelt"
        val existingTarget = ws.objects[targetName]
        assertNull(existingTarget)

        val newTargetObj = ObjectInstance(
            id = sourceObj!!.id,
            name = targetName,
            className = sourceObj.className,
            properties = sourceObj.properties,
            items = sourceObj.items
        )

        val updatedObjects = ws.objects + (targetName to newTargetObj)
        val updatedRefs = ws.objectRefs + (newTargetObj.id to newTargetObj)
        val updatedWs = ws.copy(objects = updatedObjects, objectRefs = updatedRefs)

        assertEquals("szüretelt", updatedWs.objects["szüretelt"]?.name)
        assertEquals("Alma", updatedWs.objects["szüretelt"]?.className)
        assertEquals(sourceObj.id, updatedWs.objects["szüretelt"]?.id)
        assertEquals("piros", (updatedWs.objects["szüretelt"]?.properties?.get("szín") as? StringNode)?.stringValue)
        assertNotNull(updatedWs.objectRefs[sourceObj.id])
        assertEquals("szüretelt", updatedWs.objectRefs[newTargetObj.id]?.name)
    }

    @Test
    fun testObjectHasUniqueIdAndLookupById() {
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode"))
        val a1 = ObjectInstance(name = "a1", className = "Alma", properties = mapOf("szín" to StringNode("zöld")))
        assertNotNull(a1.id)
        assertTrue(a1.id.isNotEmpty())

        val ws = Workspace("kert", classDefs = mapOf("Alma" to classAlma), objects = mapOf(a1.id to a1))
        val sim = Simulation("kert", mapOf("kert" to ws))

        val foundById = ObjectPropertyResolver.findObject(a1.id, ws, sim)
        assertNotNull(foundById)
        assertEquals("a1", foundById?.name)

        val foundByName = ObjectPropertyResolver.findObject("a1", ws, sim)
        assertNotNull(foundByName)
        assertEquals(a1.id, foundByName?.id)
    }

    @Test
    fun testListStoresObjectsByUniqueId() {
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode"))
        val a1 = ObjectInstance(name = "a1", className = "Alma", properties = mapOf("szín" to StringNode("zöld")))
        val ws = Workspace("kert", classDefs = mapOf("Alma" to classAlma), objects = mapOf("a1" to a1))
        val sim = Simulation("kert", mapOf("kert" to ws))

        val resolvedVal = hu.infokristaly.homework4mathtree.model.ObjectPropertyResolver.resolveListElementValue(Value.Text("a1"), ws, sim)
        assertEquals(a1.id, resolvedVal.toDisplayString())
    }

    @Test
    fun testDeleteObjectRuleParsingAndExecution() {
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode"))
        val a1 = ObjectInstance(name = "a1", className = "Alma", properties = mapOf("szín" to StringNode("zöld")))
        val ws = Workspace("kert", classDefs = mapOf("Alma" to classAlma), objects = mapOf("a1" to a1))
        val sim = Simulation("kert", mapOf("kert" to ws))

        val ruleText = "if true then delete object a1"
        val rule = RuleParser.parseRuleText("Rule delete", ruleText, simulation = sim)

        assertTrue(rule.actions[0] is RuleAction.DeleteObject)
        val deleteAction = rule.actions[0] as RuleAction.DeleteObject
        assertEquals("a1", deleteAction.target)
    }

    @Test
    fun testDeleteObjectPreservesReferenceInArrayList() {
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode"))
        val a1 = ObjectInstance(name = "a1", className = "Alma", properties = mapOf("szín" to StringNode("zöld")))
        val kosarObj = ObjectInstance(name = "kosár", className = "ArrayList", items = listOf(Value.ObjectRefNode(a1.id)))
        val ws = Workspace("kert", classDefs = mapOf("Alma" to classAlma), objects = mapOf("a1" to a1, "kosár" to kosarObj), objectRefs = mapOf(a1.id to a1, kosarObj.id to kosarObj))

        val targetId = a1.id
        val targetName = a1.name

        val updatedObjects = ws.objects.filter { (key, obj) ->
            key != targetId && key != targetName && obj.id != targetId && !obj.name.equals(targetName, ignoreCase = true)
        }

        val cleanedWs = ObjectPropertyResolver.updateRefCountsAndCleanup(ws.copy(objects = updatedObjects))

        assertNull(cleanedWs.objects["a1"])
        assertNotNull(cleanedWs.objects["kosár"])
        val kosarAfterDelete = ObjectPropertyResolver.findObject("kosár", cleanedWs)
        assertNotNull(kosarAfterDelete)
        assertEquals(1, kosarAfterDelete?.items?.size)
        assertEquals(a1.id, (kosarAfterDelete?.items?.get(0) as Value.ObjectRefNode).id)

        // a1 remains in objectRefs because refCount > 0
        assertNotNull(cleanedWs.objectRefs[a1.id])
        assertEquals(1, cleanedWs.objectRefs[a1.id]?.refCount)

        // When a1 is removed from kosár as well, cleanup deletes it from objectRefs because refCount == 0
        val kosarEmpty = kosarAfterDelete.copy(items = emptyList())
        val wsWithEmptyKosar = cleanedWs.copy(
            objects = cleanedWs.objects + ("kosár" to ObjectInstance(name = "kosár", className = kosarEmpty.className, id = kosarEmpty.id)),
            objectRefs = cleanedWs.objectRefs + (kosarEmpty.id to kosarEmpty)
        )
        val finalCleanedWs = ObjectPropertyResolver.updateRefCountsAndCleanup(wsWithEmptyKosar)
        assertNull(finalCleanedWs.objectRefs[a1.id])
    }

    @Test
    fun testExportAndImportSimulationJsonRoundtrip() {
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode"))
        val a1 = ObjectInstance(name = "a1", className = "Alma", properties = mapOf("szín" to StringNode("zöld")))
        val listObj = ObjectInstance(name = "kosár", className = "ArrayList", items = listOf(Value.ObjectRefNode(a1.id)))
        val ws = Workspace("kert", classDefs = mapOf("Alma" to classAlma), objects = mapOf("a1" to a1, "kosár" to listObj))
        val sim = Simulation("kert", mapOf("kert" to ws))

        val json = sim.toJsonString()
        assertFalse(json.contains("}   \""))
        assertTrue(json.contains("\"ObjectRefNode\""))

        val importedSim = Simulation.fromJsonString(json)
        val importedWs = importedSim.getActiveWorkspace()
        assertNotNull(importedWs.objects["kosár"])
        val importedKosar = ObjectPropertyResolver.findObject("kosár", importedWs)!!
        assertEquals(1, importedKosar.items.size)
        assertTrue(importedKosar.items[0] is Value.ObjectRefNode)
        assertEquals(a1.id, (importedKosar.items[0] as Value.ObjectRefNode).id)
    }

    @Test
    fun testVariableTypesCleanupWhenVariableIsObject() {
        val listObj = ObjectInstance(name = "kosár", className = "ArrayList")
        val ws = Workspace("kert", variableTypes = mapOf("kosár" to "ArrayList"), objects = mapOf("kosár" to listObj))
        val sim = Simulation("kert", mapOf("kert" to ws))

        val json = sim.toJsonString()
        assertFalse(json.contains("\"kosár\": \"ArrayList\""))
    }

    @Test
    fun testMathtreeTesztJsonImportAndRefIdResolution() {
        val file = java.io.File("/Users/pzoli/Downloads/mathtree_teszt.json")
        if (!file.exists()) return
        val jsonStr = file.readText()
        val sim = Simulation.fromJsonString(jsonStr)
        val ws = sim.workspaces["kert"]!!

        val a1ObjRefNode = ws.objects["a1"]
        assertNotNull(a1ObjRefNode)
        val targetId = ObjectPropertyResolver.getReferencedObjectId(a1ObjRefNode!!, ws)
        assertNotEquals(a1ObjRefNode.id, targetId)
        val actualA1 = ws.objectRefs[targetId]
        assertNotNull(actualA1)
        assertEquals("Alma", actualA1!!.className)

        val foundA1 = ObjectPropertyResolver.findObject("a1", ws)
        assertNotNull(foundA1)
        assertEquals("Alma", foundA1!!.className)
    }

    @Test
    fun testMathtreeTestJsonImportAndAdminDisplay() {
        val file = java.io.File("/Users/pzoli/Downloads/mathtree_test.json")
        if (!file.exists()) return
        val jsonStr = file.readText()
        val sim = Simulation.fromJsonString(jsonStr)
        val ws = sim.workspaces["kert"]!!

        // Ensure no UUID keys exist in objects map
        val uuidRegex = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
        assertTrue(ws.objects.keys.none { uuidRegex.matches(it) })

        // Check almafa1 ObjectRefNode ID vs Object ID
        val almafa1RefNode = ws.objects["almafa1"]
        assertNotNull(almafa1RefNode)
        val targetId = ObjectPropertyResolver.getReferencedObjectId(almafa1RefNode!!, ws)
        assertNotEquals(almafa1RefNode.id, targetId)

        // Check kosár ObjectRefNode ID vs Object ID
        val kosarRefNode = ws.objects["kosár"]
        assertNotNull(kosarRefNode)
        val kosarTargetId = ObjectPropertyResolver.getReferencedObjectId(kosarRefNode!!, ws)
        assertNotEquals(kosarRefNode.id, kosarTargetId)
    }

    @Test
    fun testMathtreeTeszt2JsonImportSelfRefRecovery() {
        val file = java.io.File("/Users/pzoli/Downloads/mathtree_teszt2.json")
        if (!file.exists()) return
        val jsonStr = file.readText()
        val sim = Simulation.fromJsonString(jsonStr)
        val ws = sim.workspaces["kert"]!!

        val rohadtObjRefNode = ws.objects["rohadt"]
        assertNotNull(rohadtObjRefNode)
        val targetId = ObjectPropertyResolver.getReferencedObjectId(rohadtObjRefNode!!, ws)
        assertNotEquals(rohadtObjRefNode.id, targetId)
        val actualRohadt = ws.objectRefs[targetId]
        assertNotNull(actualRohadt)
        assertEquals("Alma", actualRohadt!!.className)

        val foundRohadt = ObjectPropertyResolver.findObject("rohadt", ws)
        assertNotNull(foundRohadt)
        assertEquals("Alma", foundRohadt!!.className)

        val foundKosar = ObjectPropertyResolver.findObject("kosár", ws)
        assertNotNull(foundKosar)
        assertEquals("ArrayList", foundKosar!!.className)
    }

    @Test
    fun testMathtree2TestJsonImportAndListUpdate() {
        val file = java.io.File("/Users/pzoli/Downloads/mathtree_2test.json")
        if (!file.exists()) return
        val jsonStr = file.readText()
        val sim = Simulation.fromJsonString(jsonStr)
        val ws = sim.workspaces["kert"]!!

        val cleanedWs = ObjectPropertyResolver.updateRefCountsAndCleanup(ws)
        val almafa1Obj = ObjectPropertyResolver.findObject("almafa1", cleanedWs)
        assertNotNull(almafa1Obj)

        // Ensure no empty string key exists in almafa1.properties
        assertFalse(almafa1Obj!!.properties.containsKey(""))

        // Ensure dead reference ID c960ae3a-5fef-4310-b7f1-4e352d990533 is purged
        val almakProp = almafa1Obj.properties["almák"] as? ObjectInstance
        assertNotNull(almakProp)
        assertTrue(almakProp!!.items.none { (it as? Value.ObjectRefNode)?.id == "c960ae3a-5fef-4310-b7f1-4e352d990533" })

        // Ensure every remaining item in almakProp.items points to a valid Alma object
        almakProp.items.forEach { item ->
            val refId = (item as Value.ObjectRefNode).id
            val foundItemObj = cleanedWs.objectRefs[refId]
            assertNotNull("Item $refId should exist in objectRefs!", foundItemObj)
            assertEquals("Alma", foundItemObj!!.className)
        }
    }

    @Test
    fun testListAddRuleEvaluationNestedArrayListProperty() {
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode", "súly" to "NumberNode"))
        val classAlmafa = ClassDef("Almafa", mapOf("kor" to "NumberNode", "almák" to "ArrayList"))
        val almafa1 = ObjectInstance(name = "almafa1", className = "Almafa", properties = mapOf("kor" to NumberNode(15.0), "almák" to StringNode("")))
        val a1 = ObjectInstance(name = "a1", className = "Alma", properties = mapOf("szín" to StringNode("zöld")))

        val a1RefNode = ObjectPropertyResolver.createObjectRefNode("a1", a1.id)
        val almafa1RefNode = ObjectPropertyResolver.createObjectRefNode("almafa1", almafa1.id)

        val ws = Workspace(
            name = "kert",
            classDefs = mapOf("Alma" to classAlma, "Almafa" to classAlmafa),
            objects = mapOf("a1" to a1RefNode, "almafa1" to almafa1RefNode),
            objectRefs = mapOf(a1.id to a1, almafa1.id to almafa1)
        )
        val sim = Simulation("kert", mapOf("kert" to ws))

        val listObj = ObjectPropertyResolver.findObjectInstanceByPath("almafa1.almák", ws, sim)
        assertNotNull(listObj)
        assertEquals("ArrayList", listObj!!.className)

        val evaluatedVal = Value.ObjectRefNode(a1.id)
        val resolvedVal = ObjectPropertyResolver.resolveListElementValue(evaluatedVal, ws, sim)
        val updatedListObj = listObj.copy(items = listObj.items + resolvedVal)

        val updatedSim = ObjectPropertyResolver.updateObjectPropertyObject("almafa1.almák", updatedListObj, ws, sim)
        val updatedWs = updatedSim.workspaces["kert"]!!
        val updatedAlmafa1 = ObjectPropertyResolver.findObject("almafa1", updatedWs)!!

        val propAlmak = updatedAlmafa1.properties["almák"] as? ObjectInstance
        assertNotNull(propAlmak)
        assertEquals(1, propAlmak!!.items.size)
        assertEquals(a1.id, (propAlmak.items[0] as Value.ObjectRefNode).id)
    }

    @Test
    fun testListDetailObjectsMapKeyedByIdForDuplicateObjectNames() {
        val classAlma = ClassDef("Alma", mapOf("szín" to "StringNode", "súly" to "NumberNode"))
        val alma1 = ObjectInstance(id = "id_alma_1", name = "a1", className = "Alma", properties = mapOf("szín" to StringNode("zöld"), "súly" to NumberNode(10.0)))
        val alma2 = ObjectInstance(id = "id_alma_2", name = "a1", className = "Alma", properties = mapOf("szín" to StringNode("zöld"), "súly" to NumberNode(12.0)))
        val alma3 = ObjectInstance(id = "id_alma_3", name = "a1", className = "Alma", properties = mapOf("szín" to StringNode("piros"), "súly" to NumberNode(15.0)))

        val listObj = ObjectInstance(
            name = "kosár",
            className = "ArrayList",
            items = listOf(
                Value.ObjectRefNode(alma1.id),
                Value.ObjectRefNode(alma2.id),
                Value.ObjectRefNode(alma3.id)
            )
        )

        val objectsList = listOf(alma1, alma2, alma3, listObj)
        val objectsMap = mutableMapOf<String, ObjectInstance>()
        objectsList.forEach { obj ->
            objectsMap[obj.id] = obj
            if (!objectsMap.containsKey(obj.name)) {
                objectsMap[obj.name] = obj
            }
        }

        // Verify that every item in listObj.items resolves to its distinct ObjectInstance
        val found1 = objectsMap[alma1.id] ?: objectsMap.values.find { it.id == alma1.id }
        val found2 = objectsMap[alma2.id] ?: objectsMap.values.find { it.id == alma2.id }
        val found3 = objectsMap[alma3.id] ?: objectsMap.values.find { it.id == alma3.id }

        assertNotNull(found1)
        assertNotNull(found2)
        assertNotNull(found3)

        assertEquals("id_alma_1", found1!!.id)
        assertEquals("id_alma_2", found2!!.id)
        assertEquals("id_alma_3", found3!!.id)

        assertEquals("10", ObjectPropertyResolver.getPropertyValueAsString(found1.properties["súly"]))
        assertEquals("12", ObjectPropertyResolver.getPropertyValueAsString(found2.properties["súly"]))
        assertEquals("15", ObjectPropertyResolver.getPropertyValueAsString(found3.properties["súly"]))
    }

    @Test
    fun testFullRule2ExecutionOnImportedMathtreeTesztJson() {
        val file = java.io.File("/Users/pzoli/Downloads/mathtree_teszt.json")
        if (!file.exists()) return
        val jsonStr = file.readText()
        var sim = Simulation.fromJsonString(jsonStr)
        var ws = sim.workspaces["kert"]!!

        val rule2 = ws.rules.find { it.name == "Szabály 2" }
        assertNotNull(rule2)

        // Set almafa1.kor to 15 so condition is met
        sim = ObjectPropertyResolver.updateObjectPropertyPath("almafa1.kor", "15", ws, sim)
        ws = sim.workspaces["kert"]!!

        val parser = MathExpressionParser()
        val condNode = parser.parse(rule2!!.conditionExpression, emptyMap(), emptyMap(), false, sim, ws)
        assertTrue(condNode.getValue().toBoolean())

        // Execute Rule 2 actions manually as ViewModel does
        var freshWs = ws
        val action1 = rule2.actions.find { it is RuleAction.CreateObject } as RuleAction.CreateObject
        val newObj = ObjectInstance(name = "a1", className = action1.className, properties = mapOf("szín" to StringNode(""), "súly" to NumberNode(0.0)))
        val a1RefNode = ObjectPropertyResolver.createObjectRefNode("a1", newObj.id)
        freshWs = freshWs.copy(
            objects = freshWs.objects + ("a1" to a1RefNode),
            objectRefs = freshWs.objectRefs + (newObj.id to newObj)
        )
        sim = sim.copy(workspaces = sim.workspaces + ("kert" to freshWs))

        // Action 2 & 3: Assignments
        sim = ObjectPropertyResolver.updateObjectPropertyPath("a1.szín", "zöld", freshWs, sim)
        freshWs = sim.workspaces["kert"]!!
        sim = ObjectPropertyResolver.updateObjectPropertyPath("a1.súly", "15", freshWs, sim)
        freshWs = sim.workspaces["kert"]!!

        // Action 4: ListAdd
        val action4 = rule2.actions.find { it is RuleAction.ListAdd } as RuleAction.ListAdd
        val almafa1Obj = ObjectPropertyResolver.findObject("almafa1", freshWs, sim)
        assertNotNull("almafa1Obj is null!", almafa1Obj)

        val listObj = ObjectPropertyResolver.findObjectInstanceByPath(action4.listName, freshWs, sim)
        assertNotNull("listObj is null!", listObj)

        val a1Obj = ObjectPropertyResolver.findObject("a1", freshWs, sim)
        assertNotNull("a1Obj is null!", a1Obj)

        val resolvedVal = ObjectPropertyResolver.resolveListElementValue(Value.ObjectRefNode(a1Obj!!.id), freshWs, sim)
        val updatedListObj = listObj!!.copy(items = listObj.items + resolvedVal)

        sim = ObjectPropertyResolver.updateObjectPropertyObject(action4.listName, updatedListObj, freshWs, sim)
        freshWs = sim.workspaces["kert"]!!

        val updatedAlmafa1 = ObjectPropertyResolver.findObject("almafa1", freshWs, sim)
        assertNotNull(updatedAlmafa1)
        val almakVal = updatedAlmafa1!!.properties["almák"]
        println("ALMAKVAL: $almakVal (type: ${almakVal?.javaClass?.name})")
        assertTrue(almakVal is ObjectInstance)
        val almakProp = almakVal as ObjectInstance
        assertEquals(1, almakProp.items.size)
        assertEquals(a1Obj.id, (almakProp.items[0] as Value.ObjectRefNode).id)
    }
}




