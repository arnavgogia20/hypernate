/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import hu.bme.mit.ftsrg.hypernate.registry.SerializationException;
import hu.bme.mit.ftsrg.hypernate.util.JSON;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.hyperledger.fabric.shim.ChaincodeStub;
import org.hyperledger.fabric.shim.ledger.KeyValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Converts a {@link Query} AST into a CouchDB-compatible JSON selector and executes it against the
 * Fabric ledger via {@link ChaincodeStub#getQueryResult(String)}.
 *
 * <p>This is the <b>only</b> class in the query package that knows about JSON structure and the
 * ChaincodeStub. It enforces a strict separation of concerns: the builder layer constructs the
 * query intent, and this class handles the translation and execution.
 *
 * <h3>JSON Output Format</h3>
 *
 * <pre>{@code
 * {
 *   "selector": {
 *     "color": "blue",
 *     "size": { "$gt": 10 }
 *   },
 *   "limit": 10
 * }
 * }</pre>
 *
 * <h3>Operator Mapping</h3>
 *
 * <ul>
 *   <li>{@link Operator#EQUALS} → direct value: {@code "field": value}
 *   <li>{@link Operator#GREATER_THAN} → wrapped: {@code "field": {"$gt": value}}
 * </ul>
 */
public class QueryExecutor {

  private static final Logger logger = LoggerFactory.getLogger(QueryExecutor.class);
  private static final ObjectMapper objectMapper = new ObjectMapper();

  private final ChaincodeStub stub;

  /**
   * Creates a new QueryExecutor bound to the given stub.
   *
   * @param stub the Fabric chaincode stub to execute queries against
   */
  public QueryExecutor(final ChaincodeStub stub) {
    this.stub = stub;
  }

  /**
   * Execute a query: convert to JSON, call the stub, and deserialize the results.
   *
   * @param query the query AST to execute
   * @param <T> the entity type
   * @return a list of matching entities
   * @throws QueryExecutionException if the query execution or deserialization fails
   */
  public <T> List<T> execute(final Query<T> query) {
    final String jsonQuery = toJson(query);
    logger.debug("Executing CouchDB rich query: {}", jsonQuery);

    try {
      final Iterator<KeyValue> resultIterator = stub.getQueryResult(jsonQuery).iterator();
      final Iterable<KeyValue> iterable = () -> resultIterator;

      return StreamSupport.stream(iterable.spliterator(), false)
          .map(
              kv -> {
                logger.debug("Query result key: {}", kv.getKey());
                return JSON.deserialize(kv.getStringValue(), query.getEntityType());
              })
          .collect(Collectors.toList());

    } catch (final Exception e) {
      throw new QueryExecutionException("Failed to execute rich query: " + jsonQuery, e);
    }
  }

  /**
   * Convert a {@link Query} into a CouchDB Mango-compatible JSON selector string.
   *
   * <p>Package-private for testability.
   *
   * @param query the query AST
   * @return the JSON string
   * @throws SerializationException if JSON serialization fails
   */
  String toJson(final Query<?> query) {
    final Map<String, Object> root = new LinkedHashMap<>();

    // Build the selector object
    final Map<String, Object> selector = new LinkedHashMap<>();
    for (final Condition condition : query.getConditions()) {
      selector.put(condition.field(), mapConditionValue(condition));
    }
    root.put("selector", selector);

    // Add limit if set
    if (query.hasLimit()) {
      root.put("limit", query.getLimit());
    }

    try {
      return objectMapper.writeValueAsString(root);
    } catch (final JsonProcessingException e) {
      throw new SerializationException("Failed to serialize query to JSON", e);
    }
  }

  /**
   * Map a single condition to its JSON-compatible value representation.
   *
   * <ul>
   *   <li>For {@link Operator#EQUALS}: returns the value directly (e.g., {@code "blue"})
   *   <li>For {@link Operator#GREATER_THAN}: returns a map (e.g., {@code {"$gt": 10}})
   * </ul>
   */
  private Object mapConditionValue(final Condition condition) {
    if (condition.operator().isDirectValue()) {
      return condition.value();
    }

    // Wrapped operator: {"$gt": value}
    final Map<String, Object> operatorMap = new LinkedHashMap<>();
    operatorMap.put(condition.operator().getCouchDbOperator(), condition.value());
    return operatorMap;
  }
}
