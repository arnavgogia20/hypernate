/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

/**
 * An immutable condition in a rich query, representing a single field constraint.
 *
 * <p>A condition captures: which field to filter on, what operator to apply, and what value to
 * compare against. This is the atomic unit of the query AST.
 *
 * <p>Examples:
 *
 * <ul>
 *   <li>{@code new Condition("color", Operator.EQUALS, "blue")} → {@code "color": "blue"}
 *   <li>{@code new Condition("size", Operator.GREATER_THAN, 10)} → {@code "size": {"$gt": 10}}
 * </ul>
 *
 * @param field the entity field name to filter on
 * @param operator the comparison operator
 * @param value the value to compare the field against
 */
public record Condition(String field, Operator operator, Object value) {

  /**
   * Creates a new condition with validation.
   *
   * @param field the entity field name (must not be null or blank)
   * @param operator the comparison operator (must not be null)
   * @param value the comparison value (must not be null)
   */
  public Condition {
    if (field == null || field.isBlank()) {
      throw new IllegalArgumentException("Field name must not be null or blank");
    }
    if (operator == null) {
      throw new IllegalArgumentException("Operator must not be null");
    }
    if (value == null) {
      throw new IllegalArgumentException("Value must not be null");
    }
  }
}
