/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.car.scalableui.model

/** Parses and evaluates algebraic condition expressions of properties. */
abstract class PanelPropertyExpression {

    /**
     * Evaluates the expression using the given [provider].
     *
     * @param provider The provider of property states.
     * @return `true` if the expression evaluates to `true`, `false` otherwise.
     */
    abstract fun evaluate(provider: PanelPropertyProvider): Boolean

    companion object {
        /**
         * Parses the string [expression] into a [PanelPropertyExpression] tree.
         *
         * @param expression The string expression (e.g. `prop1,-prop2`).
         * @param panelId The contextual panel ID.
         * @return The parsed [PanelPropertyExpression] root node.
         * @throws IllegalArgumentException If the expression string is empty or syntactically malformed.
         */
        @JvmStatic
        fun parse(expression: String, panelId: String): PanelPropertyExpression {
            return parseExpression(expression.trim(), panelId)
        }

        /** Represents a default, empty abstract syntax tree predicate. */
        @JvmField
        val EMPTY: PanelPropertyExpression = object : PanelPropertyExpression() {
            override fun evaluate(provider: PanelPropertyProvider): Boolean {
                return true
            }

            override fun toString(): String {
                return "EMPTY"
            }
        }

        private fun parseExpression(expr: String, panelId: String): PanelPropertyExpression {
            require(expr.isNotEmpty()) { "Empty expression" }

            // 1. Handle outer-most encompassing parentheses (e.g. `(prop1|prop2)`)
            if (expr.startsWith("(") && expr.endsWith(")")) {
                var depth = 0
                var matching = true
                for (i in 0 until expr.length - 1) {
                    val c = expr[i]
                    if (c == '(') {
                        depth++
                    } else if (c == ')') {
                        depth--
                    }
                    if (depth == 0 && i > 0) {
                        matching = false
                        break
                    }
                }
                if (matching) {
                    return parseExpression(expr.substring(1, expr.length - 1).trim(), panelId)
                }
            }

            // 2. Parse Logical OR (`|`)
            val orParts = splitByOperator(expr, '|')
            if (orParts.size > 1) {
                return OrExpression(orParts.map { parseExpression(it.trim(), panelId) })
            }

            // 3. Parse Logical AND (`,`)
            val andParts = splitByOperator(expr, ',')
            if (andParts.size > 1) {
                return AndExpression(andParts.map { parseExpression(it.trim(), panelId) })
            }

            // 4. Parse Logical NOT (`-`)
            if (expr.startsWith("-")) {
                return NotExpression(parseExpression(expr.substring(1).trim(), panelId))
            }

            // 5. Leaf Node: Literal Property ID
            return SinglePropertyExpression(expr, panelId)
        }

        private fun splitByOperator(expr: String, op: Char): List<String> {
            val parts = ArrayList<String>()
            var depth = 0
            var lastSplit = 0
            for (i in expr.indices) {
                val c = expr[i]
                if (c == '(') {
                    depth++
                } else if (c == ')') {
                    depth--
                } else if (c == op && depth == 0) {
                    parts.add(expr.substring(lastSplit, i))
                    lastSplit = i + 1
                }
            }
            parts.add(expr.substring(lastSplit))
            return parts
        }
    }

    /** Leaf-node representation for an individual [PanelProperty] active state query. */
    private class SinglePropertyExpression(
        rawPropertyId: String,
        defaultPanelId: String
    ) : PanelPropertyExpression() {
        val propertyId: String
        val panelId: String

        init {
            requireNotNull(rawPropertyId) { "rawPropertyId must not be null" }
            requireNotNull(defaultPanelId) { "defaultPanelId must not be null" }

            if (rawPropertyId.contains(".")) {
                val parts = rawPropertyId.split('.')
                require(parts.size == 2) {
                    "Invalid property expression namespace syntax: '$rawPropertyId'"
                }
                panelId = parts[0]
                propertyId = parts[1]
            } else {
                panelId = defaultPanelId
                propertyId = rawPropertyId
            }
        }

        override fun evaluate(provider: PanelPropertyProvider): Boolean {
            return provider.isPropertyActive(panelId, propertyId)
        }

        override fun toString(): String = propertyId
    }

    /** Negation node enforcing a logical `NOT` inversion against a sub-expression. */
    private class NotExpression(
        private val subExpr: PanelPropertyExpression
    ) : PanelPropertyExpression() {
        init {
            requireNotNull(subExpr) { "subExpr must not be null" }
        }

        override fun evaluate(provider: PanelPropertyProvider): Boolean {
            return !subExpr.evaluate(provider)
        }

        override fun toString(): String = "-$subExpr"
    }

    /** Conjunctive node enforcing logical `AND` across a collection of sub-expressions. */
    private class AndExpression(
        private val subExprs: List<PanelPropertyExpression>
    ) : PanelPropertyExpression() {
        init {
            requireNotNull(subExprs) { "subExprs must not be null" }
        }

        override fun evaluate(provider: PanelPropertyProvider): Boolean {
            for (expr in subExprs) {
                if (!expr.evaluate(provider)) {
                    return false
                }
            }
            return true
        }

        override fun toString(): String {
            return "(" + subExprs.joinToString(",") { it.toString() } + ")"
        }
    }

    /** Disjunctive node enforcing logical `OR` across a collection of sub-expressions. */
    private class OrExpression(
        private val subExprs: List<PanelPropertyExpression>
    ) : PanelPropertyExpression() {
        init {
            requireNotNull(subExprs) { "subExprs must not be null" }
        }

        override fun evaluate(provider: PanelPropertyProvider): Boolean {
            for (expr in subExprs) {
                if (expr.evaluate(provider)) {
                    return true
                }
            }
            return false
        }

        override fun toString(): String {
            return "(" + subExprs.joinToString("|") { it.toString() } + ")"
        }
    }
}
