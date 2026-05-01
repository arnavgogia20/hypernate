/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

/**
 * Supported query operators for CouchDB Mango selectors.
 *
 * <p>Each operator maps to a specific CouchDB selector syntax:
 *
 * <ul>
 *   <li>{@link #EQUALS} — direct value assignment ({@code "field": value})
 *   <li>{@link #GREATER_THAN} — wrapped operator ({@code "field": {"$gt": value}})
 *   <li>{@link #LESS_THAN} — wrapped operator ({@code "field": {"$lt": value}})
 * </ul>
 *
 * <p><b>Extension point:</b> Adding a new operator requires:
 *
 * <ol>
 *   <li>Add the enum constant with its CouchDB operator string
 *   <li>Add a corresponding DSL method in {@link ConditionBuilder}
 *   <li>(Optional) Handle special JSON serialization in {@link QueryExecutor#mapConditionValue} if
 *       the operator requires non-standard mapping
 * </ol>
 */
public enum Operator {

  /** Equality match. Maps to direct value assignment in CouchDB selectors. */
  EQUALS(null),

  /** Greater-than comparison. Maps to {@code "$gt"} in CouchDB selectors. */
  GREATER_THAN("$gt"),

  /** Less-than comparison. Maps to {@code "$lt"} in CouchDB selectors. */
  LESS_THAN("$lt");

  private final String couchDbOperator;

  Operator(final String couchDbOperator) {
    this.couchDbOperator = couchDbOperator;
  }

  /**
   * Returns the CouchDB operator string, or {@code null} for direct value operators like EQUALS.
   *
   * @return the CouchDB operator string (e.g., {@code "$gt"}), or {@code null}
   */
  public String getCouchDbOperator() {
    return couchDbOperator;
  }

  /**
   * Whether this operator uses direct value assignment (no wrapper object).
   *
   * @return {@code true} if the value is assigned directly to the field in the selector
   */
  public boolean isDirectValue() {
    return couchDbOperator == null;
  }
}
