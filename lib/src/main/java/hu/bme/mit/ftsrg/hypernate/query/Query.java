/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

import java.util.List;

/**
 * An immutable AST-like representation of a CouchDB rich query.
 *
 * <p>A {@code Query} captures the complete intent of a user's query: the entity type to query for,
 * the list of filtering conditions, and an optional result limit. This is a pure data structure
 * with no JSON logic or execution behavior.
 *
 * <p>Instances are created exclusively by {@link QueryBuilder} — the constructor is package-private
 * to enforce this invariant.
 *
 * <p><b>Extension point:</b> This AST is designed to accommodate future query capabilities (e.g.,
 * sort specifications, field projections) by adding new fields without breaking the existing
 * builder/executor contract.
 *
 * @param <T> the entity type being queried
 */
public final class Query<T> {

  private final Class<T> entityType;
  private final List<Condition> conditions;
  private final int limit;

  /**
   * Package-private constructor — only {@link QueryBuilder} should create Query instances.
   *
   * @param entityType the entity class being queried
   * @param conditions the list of filtering conditions (defensively copied)
   * @param limit the maximum number of results (0 means no limit)
   */
  Query(final Class<T> entityType, final List<Condition> conditions, final int limit) {
    this.entityType = entityType;
    this.conditions = List.copyOf(conditions);
    this.limit = limit;
  }

  /**
   * Returns the entity type this query targets.
   *
   * @return the entity class
   */
  public Class<T> getEntityType() {
    return entityType;
  }

  /**
   * Returns the unmodifiable list of conditions in this query.
   *
   * @return the conditions
   */
  public List<Condition> getConditions() {
    return conditions;
  }

  /**
   * Returns the result limit, or 0 if no limit was set.
   *
   * @return the limit
   */
  public int getLimit() {
    return limit;
  }

  /**
   * Whether a result limit has been set.
   *
   * @return {@code true} if limit is greater than 0
   */
  public boolean hasLimit() {
    return limit > 0;
  }

  @Override
  public String toString() {
    return String.format(
        "Query{entityType=%s, conditions=%s, limit=%d}",
        entityType.getSimpleName(), conditions, limit);
  }
}
