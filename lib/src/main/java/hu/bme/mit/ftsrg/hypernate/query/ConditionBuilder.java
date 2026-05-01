/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

/**
 * A transient builder for capturing a single field condition in the query DSL.
 *
 * <p>A {@code ConditionBuilder} is created by {@link QueryBuilder#where(String)} or {@link
 * QueryBuilder#and(String)} and exists only long enough to capture the operator and value for the
 * current field. Once an operator method is called (e.g., {@link #is(Object)} or {@link
 * #greaterThan(Object)}), a {@link Condition} is finalized and control returns to the parent {@link
 * QueryBuilder}.
 *
 * <p>Usage:
 *
 * <pre>{@code
 * // .where("color") creates a ConditionBuilder
 * // .is("blue") finalizes the condition and returns QueryBuilder
 * builder.where("color").is("blue")
 * }</pre>
 *
 * <p>This class contains <b>no JSON logic</b> and <b>no execution logic</b>.
 *
 * @param <T> the entity type of the parent QueryBuilder
 */
public final class ConditionBuilder<T> {

  private final QueryBuilder<T> parent;
  private final String field;

  /**
   * Package-private constructor — only {@link QueryBuilder} should create instances.
   *
   * @param parent the parent QueryBuilder to return to after condition capture
   * @param field the field name this condition applies to
   */
  ConditionBuilder(final QueryBuilder<T> parent, final String field) {
    this.parent = parent;
    this.field = field;
  }

  /**
   * Sets the condition to an equality match.
   *
   * <p>Example: {@code .where("color").is("blue")} produces the condition {@code color = "blue"}.
   *
   * @param value the value to match against
   * @return the parent {@link QueryBuilder} for continued chaining
   */
  public QueryBuilder<T> is(final Object value) {
    parent.addCondition(new Condition(field, Operator.EQUALS, value));
    return parent;
  }

  /**
   * Sets the condition to a greater-than comparison.
   *
   * <p>Example: {@code .where("size").greaterThan(10)} produces the condition {@code size > 10}.
   *
   * @param value the value to compare against
   * @return the parent {@link QueryBuilder} for continued chaining
   */
  public QueryBuilder<T> greaterThan(final Object value) {
    parent.addCondition(new Condition(field, Operator.GREATER_THAN, value));
    return parent;
  }

  /**
   * Sets the condition to a less-than comparison.
   *
   * <p>Example: {@code .where("size").lessThan(100)} produces the condition {@code size < 100}.
   *
   * @param value the value to compare against
   * @return the parent {@link QueryBuilder} for continued chaining
   */
  public QueryBuilder<T> lessThan(final Object value) {
    parent.addCondition(new Condition(field, Operator.LESS_THAN, value));
    return parent;
  }
}
