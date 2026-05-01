/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

/**
 * Sort direction for query results.
 *
 * <p>Maps to CouchDB sort syntax: {@code [{"field": "asc"}]} or {@code [{"field": "desc"}]}.
 *
 * <p><b>Future extension:</b> This enum is provided as a design extension point. The {@link
 * QueryBuilder} DSL is designed to support {@code .sortBy("field", SortOrder.ASC)} in a future
 * iteration when the {@link Query} AST and {@link QueryExecutor} JSON mapping are extended to
 * include sort specifications.
 *
 * @see Query
 * @see QueryBuilder
 */
public enum SortOrder {

  /** Ascending sort order. Maps to {@code "asc"} in CouchDB sort syntax. */
  ASC("asc"),

  /** Descending sort order. Maps to {@code "desc"} in CouchDB sort syntax. */
  DESC("desc");

  private final String couchDbDirection;

  SortOrder(final String couchDbDirection) {
    this.couchDbDirection = couchDbDirection;
  }

  /**
   * Returns the CouchDB sort direction string.
   *
   * @return {@code "asc"} or {@code "desc"}
   */
  public String getCouchDbDirection() {
    return couchDbDirection;
  }
}
