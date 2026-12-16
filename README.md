# Homework4MathTree

This Android project make a binary tree about mathematical expressions.
You can add variables and additional self defined functions to the expression.
Expressions evaluated after each variable change.

![Screenshot1](docs/IMG_0001.png)

---

# Rule System and Expression Language Documentation

This document describes all rule types, syntax structures, and actions supported by the **Homework4MathTree** application, illustrated with comprehensive examples.

---

## Table of Contents
1. [Basic Rule Structure](#1-basic-rule-structure)
2. [Structure of Conditions](#2-structure-of-conditions)
   - [2.1 Comparisons and Data Types](#21-comparisons-and-data-types)
   - [2.2 Logical Operations and Negation](#22-logical-operations-and-negation)
   - [2.3 Mathematical Operations and Functions](#23-mathematical-operations-and-functions)
   - [2.4 Inspecting Object Properties (Dot Notation)](#24-inspecting-object-properties-dot-notation)
   - [2.5 Lists and Variable-Based Indexing in Conditions](#25-lists-and-variable-based-indexing-in-conditions)
3. [Rule Actions (Consequences after `then`)](#3-rule-actions-consequences-after-then)
   - [3.1 Variable Assignment](#31-variable-assignment)
   - [3.2 Embedded Object Property Assignment](#32-embedded-object-property-assignment)
   - [3.3 Invoking Rule Groups / Focus Change](#33-invoking-rule-groups--focus-change)
   - [3.4 Timer Control (Start / Stop Timer)](#34-timer-control-start--stop-timer)
   - [3.5 Object Instantiation (Create Object)](#35-object-instantiation-create-object)
   - [3.6 Object Deletion (Delete Object)](#36-object-deletion-delete-object)
   - [3.7 List Instantiation (Create List / ArrayList)](#37-list-instantiation-create-list--arraylist)
   - [3.8 List Operations and Variable-Based Indexing](#38-list-operations-and-variable-based-indexing)
   - [3.9 Displaying a Toaster Message (Make a Toaster Message)](#39-displaying-a-toaster-message-make-a-toaster-message)
4. [Multi-Action Rules](#4-multi-action-rules)
5. [Forward Chaining and Timers](#5-forward-chaining-and-timers)

---

## 1. Basic Rule Structure

Rules follow two primary syntactic forms:

### A) Conditional Rule (`if ... then ...`)
Executed when the specified logical condition evaluates to `true`.
```text
if <condition> then <action1> [then <action2> ...]
```
*Example:*
```text
if temp > 25 then start timer AC Timer
```

### B) Unconditional Rule (`unconditionally ...`)
Executed without evaluating a condition. These rules do not run during general automated rule evaluation; they are evaluated strictly when focus is explicitly shifted to their label (e.g. initial `init` rules).
```text
unconditionally <action1> [then <action2> ...]
```
*Example:*
```text
unconditionally create list basket then conclude that i = 0
```

---

## 2. Structure of Conditions

### 2.1 Comparisons and Data Types
Numbers, strings, and boolean values can be compared in conditions using standard relational operators:
* Equal: `==`
* Not equal: `!=`
* Less than, Greater than: `<`, `>`
* Less than or equal, Greater than or equal: `<=`, `>=`

*Examples:*
```text
// Numeric comparisons
if x1 <= 10 then conclude that x1 = x1 + 2

// String comparisons
if status == "active" then invoke Climate rules
if apple1.color != "red" then conclude that apple1.color = "red"

// Boolean value checks (true / false / boolean variables)
if isHot == true then invoke Climate rules
if autoMode == false then conclude that autoMode = true
```

---

### 2.2 Logical Operations and Negation
Multiple sub-conditions can be combined using logical operators:
* Logical AND: `and` or `&&`
* Logical OR: `or` or `||`
* Logical NOT: `not` or `!`

*Examples:*
```text
// Logical AND
if temp > 25 and humidity > 60 then start timer AC Timer
if x >= 0 && x <= 100 then conclude that validRange = true

// Logical OR
if temp > 30 or isEmergency == true then invoke Emergency rules
if status == "error" || status == "stopped" then conclude that systemReady = false

// Negation
if not isRunning then start timer AC Timer
if !(temp <= 20) then conclude that alert = "Hot weather"
```

---

### 2.3 Mathematical Operations and Functions
Conditions support arbitrary arithmetic expressions, operator precedence, parentheses, and built-in functions:
* Basic arithmetic: `+`, `-`, `*`, `/`
* Exponentiation and roots: `^`, `√`, `sqrt()`
* Trigonometry: `sin()`, `cos()`, `tan()`, `cot()` (in degree or radian mode)
* Constants: `pi`, `π`, `e`

*Examples:*
```text
// Exponentiation and roots
if sqrt(a ^ 2 + b ^ 2) > 10 then conclude that largeDistance = true
if 3 √ 27 == 3 then conclude that mathOk = true

// Trigonometry
if sin(angle) > 0.5 then conclude that direction = "upward"

// Computations on both sides of the condition
if 2 * x + 5 < y / 2 then conclude that x = x + 1
```

---

### 2.4 Inspecting Object Properties (Dot Notation)
Fields of structured objects (and nested objects) can be accessed using dot notation (`.`):

*Examples:*
```text
// Accessing an object within the active workspace
if greenAppleTree.apples.color == "green" then conclude that greenAppleTree.apples.color == "red"
if greenAppleTree.apples.weight >= 150 then conclude that ripe = true

// Qualified path access across workspaces (Workspace.Object.Property)
if Main_Workspace.greenAppleTree.apples.color == "red" then invoke Harvest rules
```

---

### 2.5 Lists and Variable-Based Indexing in Conditions
Elements, properties, and states of `ArrayList` instances can be directly queried in conditions:

#### A) Indexing with Constant Numbers, **Variables**, and **Expressions**:
```text
// 1. Constant index
if basket[0] == "apple" then conclude that firstApple = true

// 2. VARIABLE-BASED INDEXING (e.g. index determined by the value of variable 'i')
if basket[i] == "apple" then set basket[i] = "redApple"

// 3. Arbitrary expressions as index
if basket[i + 1] == "pear" then conclude that nextPear = true
if numbers[idx * 2] > 100 then invoke LargeNumber rules
if basket[basket.size - 1] == "plum" then conclude that lastPlum = true
```

#### B) List Size, Length, and Emptiness:
```text
// .size / .length or size() / length()
if basket.size >= 5 then invoke FullBasket rules
if length(numbers) == 0 then add 1 to numbers

// .isEmpty or isEmpty()
if basket.isEmpty then add "first_item" to basket
if isEmpty(basket) == false then conclude that hasItem = true
```

#### C) Containment Check (`contains`):
```text
if basket contains "apple" then remove "apple" from basket
if not (basket contains "plum") then add "plum" to basket
if contains(numbers, 42) then conclude that foundTarget = true
```

#### D) Search and Built-in List Functions:
```text
if indexOf(basket, "apple") == 0 then conclude that appleIsFirst = true
if first(basket) == "apple" then conclude that initialItem = "apple"
if last(basket) == "plum" then conclude that finalItem = "plum"
```

---

## 3. Rule Actions (Consequences after `then`)

List of actions executable upon condition fulfillment:

### 3.1 Variable Assignment
Assigns a new value to an existing or new workspace variable.
* Keyword format: `conclude that <variable> = <expression>`
* Concise format: `<variable> = <expression>`

*Examples:*
```text
// Constant assignment
if isHot == true then conclude that status = "Cooling_required"

// Expression evaluation and assignment
if temp > 25 then conclude that deltaTemp = temp - 25

// Self-referencing variable mutation (increment, decrement)
if x1 <= 10 then conclude that x1 = x1 + 2

// Concise syntax without 'conclude that'
if x < 5 then x = x + 1
```

---

### 3.2 Embedded Object Property Assignment
Updates a field of a top-level or nested object using dot notation.

*Examples:*
```text
if greenAppleTree.apples.color == "green" then conclude that greenAppleTree.apples.color == "red"
if ripe == true then conclude that greenAppleTree.apples.weight = greenAppleTree.apples.weight + 20
```

---

### 3.3 Invoking Rule Groups / Focus Change
Enqueues all rules matching the specified label into the Process Queue, including unconditional initialization rules.
* `invoke <label> rules`
* `focus on <label>`

*Examples:*
```text
if isHot == true then invoke Climate rules
if status == "start" then invoke init rules
if errorCode > 0 then focus on Alarm
```

---

### 3.4 Timer Control (Start / Stop Timer)
Starts or stops a designated `Timer`, which periodically triggers rules matching its target label.
* Start: `start timer <timerName>` (or `start <timerName>`)
* Stop: `stop timer <timerName>` (or `stop <timerName>`)

*Examples:*
```text
// Starting a timer
if temp > 25 then start timer AC Timer

// Stopping a timer
if temp <= 20 then stop timer AC Timer
```

---

### 3.5 Object Instantiation (Create Object)
Instantiates a new object from a defined class (`ClassDef`).
* Into variable: `create object from <Class> into variable <variableName>`
* Into property: `create object from <Class> into property <object.property>`

*Examples:*
```text
// Standalone object instantiation (into variable)
unconditionally create object from Apple into variable apple1
if x > 10 then create object from Apple into variable apple2

// Nested property instantiation (e.g. an apple on an apple tree)
if x < 5 then create object from Apple into property greenAppleTree.apples
```

---

### 3.6 Object Deletion (Delete Object)
Deletes an existing object instance from the workspace or clears an object property reference. If the target object is referenced inside any list (`ArrayList`), all references to it within lists are automatically removed as well.
* Keyword formats:
  * `delete object <target>` (or `delete object variable <target>`, `delete object property <target>`)
  * `delete <target>` or `destroy object <target>` or `destroy <target>` or `remove object <target>`
  * Hungarian keywords: `töröld az objektumot <target>` or `töröld <target>`

*Examples:*
```text
// Deleting a standalone workspace object instance
if apple1.weight > 200 then delete object apple1

// Deleting an object property / nested object reference
if greenAppleTree.apples != null then delete object greenAppleTree.apples

// Using syntax aliases
if status == "expired" then destroy object session1
if item.isValid == false then remove object item
```

---

### 3.7 List Instantiation (Create List / ArrayList)
Instantiates a new named dynamic list (`ArrayList` instance).
* Short format: `create list <listName>` or `create arraylist <listName>`
* Generic format: `create object from ArrayList into variable <listName>`

*Examples:*
```text
// Creating lists during initialization
unconditionally create list basket
unconditionally create list numbers

// Conditional list creation
if basketExists == false then create list basket
```

---

### 3.8 List Operations and Variable-Based Indexing

#### A) Appending an Element to the End (`add to`)
```text
add <expression> to <listName>
add <expression> to list <listName>
```
*Examples:*
```text
if basket.size < 5 then add "apple" to basket
if x > 0 then add (x * 2) to list numbers
unconditionally add 10 to numbers then add 20 to numbers
```

#### B) Inserting an Element at an Index (`insert into ... at ...`)
**The index can be any arbitrary expression or variable reference!**
```text
insert <expression> into <listName> at <indexExpression>
insert <expression> into list <listName> at <indexExpression>
```
*Examples:*
```text
// Insert at constant index (head of list)
if true then insert "orange" into basket at 0

// INSERTION BY VARIABLE (at the position determined by variable 'i')
if i >= 0 then insert "pear" into basket at i

// Insert at calculated expression index
if idx < basket.size then insert (x + 1) into list numbers at idx + 1
```

#### C) Updating an Element at an Index (`set [...] = ...` or `conclude that [...] = ...`)
**The index can be any arbitrary expression or variable reference!**
```text
set <listName>[<indexExpression>] = <expression>
conclude that <listName>[<indexExpression>] = <expression>
```
*Examples:*
```text
// Update element at constant index
if basket.size > 0 then set basket[0] = "plum"

// UPDATE BY VARIABLE INDEX (overwrites element 'i' in the list)
if basket[i] == "apple" then set basket[i] = "redApple"

// Update using calculated index expression with 'conclude that'
if idx > 0 then conclude that numbers[idx + 1] = x * 10
```

#### D) Removing an Element by Value (`remove ... from ...`)
```text
remove <expression> from <listName>
remove <expression> from list <listName>
```
*Examples:*
```text
if basket contains "apple" then remove "apple" from basket
if x == 0 then remove 0 from list numbers
```

#### E) Removing an Element by Index (`remove at ... from ...`)
**The index can be any arbitrary expression or variable reference!**
```text
remove at <indexExpression> from <listName>
remove at <indexExpression> from list <listName>
```
*Examples:*
```text
// Remove first element by constant index
if basket.size > 0 then remove at 0 from basket

// REMOVE BY VARIABLE INDEX (removes element at position 'i')
if i < basket.size then remove at i from basket

// Remove last element with calculated expression
if basket.size > 0 then remove at (basket.size - 1) from list basket
```

#### F) Clearing a List (`clear`)
```text
clear <listName>
clear list <listName>
```
*Examples:*
```text
if basket.size > 10 then clear basket
if status == "reset" then clear list numbers
```

---

### 3.9 Displaying a Toaster Message (Make a Toaster Message)
Displays a long-duration Toast notification (`Toast.LENGTH_LONG`) on the screen based on a string literal or evaluated expression.
* `make a toaster message <string_literal_or_expression>`

*Examples:*
```text
if x < 10 then make a toaster message "Warning: x is less than 10!"
if temp > 30 then make a toaster message "Overheating alert: " + temp + " °C"
```

Generated Android Code:
```kotlin
Toast.makeText(context, text, Toast.LENGTH_LONG).show();
```

---

## 4. Multi-Action Rules

Multiple actions can be sequenced in a single rule using the `then` keyword. Actions execute sequentially from left to right.

### Example 1: Variable increment, timer start, and status update
```text
if temp < 20 then conclude that x = x + 1 then start timer AC Timer then conclude that status = "AC started"
```

### Example 2: Object instantiation and property initialization
```text
unconditionally create object from Apple into variable apple2 then conclude that apple2.color = "red" then conclude that apple2.weight = 160
```

### Example 3: List creation, population, and variable-based update
```text
unconditionally create list basket then add "apple" to basket then add "pear" to basket then conclude that i = 0 then set basket[i] = "plum"
```

### Example 4: Loop-like iteration and chaining over list elements
```text
if i < basket.size and basket[i] == "greenApple" then set basket[i] = "ripeApple" then conclude that i = i + 1
```

---

## 5. Forward Chaining and Timers

### A) Forward Chaining Mechanism
When a rule has chaining enabled (`mayCauseChaining = true`):
1. Whenever the rule updates a variable, object property, or list item (e.g. `x1`, `greenAppleTree.apples.color`, `basket[i]`),
2. The engine identifies all active rules whose conditions depend on that target (e.g. `x1 <= 10` or `basket[i] == "apple"`),
3. And automatically schedules them into the **Process Queue** for immediate cascade evaluation.

*Example of a chained counter:*
```text
// 1. Initial value configuration (under 'init' label):
unconditionally conclude that x1 = 2

// 2. Chained rule: updating x1 retriggers this rule until x1 exceeds 10:
if x1 <= 10 then conclude that x1 = x1 + 2
```

### B) Timer-Driven Periodic Rule Execution
```text
// 1. Trigger rule to start the Air Conditioner (AC) timer:
if temp > 25 then start timer AC Timer

// 2. Periodic rule executed by the AC timer on each tick:
if temp > 20 then conclude that temp = temp - 1

// 3. Stop rule when target temperature is reached:
if temp <= 20 then stop timer AC Timer
```
