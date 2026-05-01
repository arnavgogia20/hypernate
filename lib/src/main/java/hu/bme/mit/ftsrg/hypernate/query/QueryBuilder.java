/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

import java.util.ArrayList;
import java.util.List;

/**
 * A fluent builder for constructing CouchDB rich queries against Fabric ledger entities.
 *
 * <p>{@code QueryBuilder} is the primary entry point for the query DSL. It supports method chaining
 * to build queries in a readable, declarative style:
 *
 * <pre>{@code
 * List<Asset> results = registry.query(Asset.class)
 *     .where("color").is("blue")
 *     .and("size").greaterThan(10)
 *     .limit(10)
 *     .execute();
 * }</pre>
 *
 * <p>This class is responsible only for accumulating query parameters. It contains <b>no JSON
 * logic</b> and <b>no stub interaction</b>. Execution is delegated entirely to {@link
 * QueryExecutor}.
 *
 * @param <T> the entity type being queried
 */
public final class QueryBuilder<T> {

  private final Class<T> entityType;
  private final QueryExecutor executor;
  private final List<Condition> conditions;
  private int limit;

  /**
   * Creates a new QueryBuilder for the given entity type.
   *
   * <p><b>Note:</b> The preferred entry point is {@link
   * hu.bme.mit.ftsrg.hypernate.registry.Registry#query(Class)}, which automatically provides the
   * executor. This constructor is public for cross-package access from the registry.
   *
   * @param entityType the class of the entity to query
   * @param executor the executor that will handle query execution
   */
  public QueryBuilder(final Class<T> entityType, final QueryExecutor executor) {
    this.entityType = entityType;
    this.executor = executor;
    this.conditions = new ArrayList<>();
    this.limit = 0;
  }

  /**
   * Begin specifying a condition on the given field.
   *
   * <p>This is the initial condition entry point. Use {@link #and(String)} for subsequent
   * conditions.
   *
   * @param field the entity field name to filter on
   * @return a {@link ConditionBuilder} to specify the operator and value
   */
  public ConditionBuilder<T> where(final String field) {
    return new ConditionBuilder<>(this, field);
  }

  /**
   * Begin specifying an additional condition on the given field.
   *
   * <p>Semantically identical to {@link #where(String)}, provided for readability in chained
   * queries.
   *
   * @param field the entity field name to filter on
   * @return a {@link ConditionBuilder} to specify the operator and value
   */
  public ConditionBuilder<T> and(final String field) {
    return new ConditionBuilder<>(this, field);
  }

  /**
   * Set the maximum number of results to return.
   *
   * @param n the result limit (must be positive)
   * @return this builder for continued chaining
   * @throws IllegalArgumentException if n is not positive
   */
  public QueryBuilder<T> limit(final int n) {
    if (n <= 0) {
      throw new IllegalArgumentException("Limit must be a positive integer, got: " + n);
    }
    this.limit = n;
    return this;
  }

  /**
   * Build the query AST and execute it against the Fabric ledger.
   *
   * @return a list of matching entities
   */
  public List<T> execute() {
    final Query<T> query = build();
    return executor.execute(query);
  }

  /**
   * Build the immutable {@link Query} AST from the accumulated state.
   *
   * <p>Package-private for testability — allows tests to inspect the built query without requiring
   * execution.
   *
   * @return the constructed Query
   */
  Query<T> build() {
    return new Query<>(entityType, conditions, limit);
  }

  /**
   * Add a condition to this builder. Package-private — called by {@link ConditionBuilder}.
   *
   * @param condition the condition to add
   */
  void addCondition(final Condition condition) {
    this.conditions.add(condition);
  }
}
