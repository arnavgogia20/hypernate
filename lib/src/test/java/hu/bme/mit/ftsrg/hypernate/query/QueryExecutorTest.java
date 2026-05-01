/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import javax.annotation.Nonnull;
import org.hyperledger.fabric.shim.ChaincodeStub;
import org.hyperledger.fabric.shim.ledger.KeyValue;
import org.hyperledger.fabric.shim.ledger.QueryResultsIterator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator.ReplaceUnderscores;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests for the Execution layer ({@link QueryExecutor}).
 *
 * <p>These tests verify:
 *
 * <ul>
 *   <li>JSON generation correctness for each operator type
 *   <li>Combined multi-condition JSON output
 *   <li>Limit inclusion/exclusion in JSON
 *   <li>End-to-end execution with mocked stub
 * </ul>
 */
@DisplayNameGeneration(ReplaceUnderscores.class)
@ExtendWith(MockitoExtension.class)
class QueryExecutorTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  @Mock private ChaincodeStub stub;

  private QueryExecutor executor;

  /** A simple test entity for deserialization. */
  private record TestAsset(String color, int size, String owner) {}

  @BeforeEach
  void setup() {
    executor = new QueryExecutor(stub);
  }

  // ── JSON Generation Tests ────────────────────────────────────────────────

  @Nested
  class json_generation_for_equals {

    @Test
    void produces_direct_value_assignment() throws JsonProcessingException {
      Query<TestAsset> query =
          new Query<>(TestAsset.class, List.of(new Condition("color", Operator.EQUALS, "blue")), 0);

      String json = executor.toJson(query);
      JsonNode root = mapper.readTree(json);

      // selector.color == "blue" (direct value, no $eq wrapper)
      assertTrue(root.has("selector"));
      assertEquals("blue", root.get("selector").get("color").asText());
    }
  }

  @Nested
  class json_generation_for_greater_than {

    @Test
    void produces_dollar_gt_wrapper() throws JsonProcessingException {
      Query<TestAsset> query =
          new Query<>(
              TestAsset.class, List.of(new Condition("size", Operator.GREATER_THAN, 10)), 0);

      String json = executor.toJson(query);
      JsonNode root = mapper.readTree(json);

      // selector.size.$gt == 10
      assertTrue(root.has("selector"));
      JsonNode sizeNode = root.get("selector").get("size");
      assertTrue(sizeNode.has("$gt"));
      assertEquals(10, sizeNode.get("$gt").asInt());
    }
  }

  @Nested
  class json_generation_for_less_than {

    @Test
    void produces_dollar_lt_wrapper() throws JsonProcessingException {
      Query<TestAsset> query =
          new Query<>(TestAsset.class, List.of(new Condition("size", Operator.LESS_THAN, 100)), 0);

      String json = executor.toJson(query);
      JsonNode root = mapper.readTree(json);

      // selector.size.$lt == 100
      assertTrue(root.has("selector"));
      JsonNode sizeNode = root.get("selector").get("size");
      assertTrue(sizeNode.has("$lt"));
      assertEquals(100, sizeNode.get("$lt").asInt());
    }
  }

  @Nested
  class json_generation_for_combined_query {

    @Test
    void produces_complete_couchdb_selector() throws JsonProcessingException {
      Query<TestAsset> query =
          new Query<>(
              TestAsset.class,
              List.of(
                  new Condition("color", Operator.EQUALS, "blue"),
                  new Condition("size", Operator.GREATER_THAN, 10)),
              10);

      String json = executor.toJson(query);
      JsonNode root = mapper.readTree(json);

      // Verify selector
      assertTrue(root.has("selector"));
      JsonNode selector = root.get("selector");
      assertEquals("blue", selector.get("color").asText());
      assertEquals(10, selector.get("size").get("$gt").asInt());

      // Verify limit
      assertTrue(root.has("limit"));
      assertEquals(10, root.get("limit").asInt());
    }

    @Test
    void omits_limit_when_not_set() throws JsonProcessingException {
      Query<TestAsset> query =
          new Query<>(TestAsset.class, List.of(new Condition("color", Operator.EQUALS, "blue")), 0);

      String json = executor.toJson(query);
      JsonNode root = mapper.readTree(json);

      assertFalse(root.has("limit"));
    }
  }

  @Nested
  class json_output_matches_couchdb_spec {

    @Test
    void full_chain_json_matches_expected_structure() throws JsonProcessingException {
      // This is the EXACT example from the POC requirements
      Query<TestAsset> query =
          new Query<>(
              TestAsset.class,
              List.of(
                  new Condition("color", Operator.EQUALS, "blue"),
                  new Condition("size", Operator.GREATER_THAN, 10)),
              10);

      String json = executor.toJson(query);

      // Parse and verify the complete structure
      JsonNode root = mapper.readTree(json);

      // Expected: {"selector":{"color":"blue","size":{"$gt":10}},"limit":10}
      assertEquals("blue", root.path("selector").path("color").asText());
      assertEquals(10, root.path("selector").path("size").path("$gt").asInt());
      assertEquals(10, root.path("limit").asInt());

      // Verify there are exactly 2 fields in selector
      assertEquals(2, root.path("selector").size());
    }
  }

  // ── End-to-End Execution Tests ───────────────────────────────────────────

  @Nested
  class end_to_end_execution {

    @Test
    void execute_calls_stub_with_correct_json() {
      given(stub.getQueryResult(anyString())).willReturn(emptyQueryResults());

      Query<TestAsset> query =
          new Query<>(TestAsset.class, List.of(new Condition("color", Operator.EQUALS, "blue")), 5);

      executor.execute(query);

      // Capture the JSON passed to the stub
      ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
      then(stub).should().getQueryResult(captor.capture());

      String capturedJson = captor.getValue();
      assertNotNull(capturedJson);
      assertTrue(capturedJson.contains("\"selector\""));
      assertTrue(capturedJson.contains("\"color\":\"blue\""));
      assertTrue(capturedJson.contains("\"limit\":5"));
      verifyNoMoreInteractions(stub);
    }

    @Test
    void execute_returns_empty_list_when_no_results() {
      given(stub.getQueryResult(anyString())).willReturn(emptyQueryResults());

      Query<TestAsset> query =
          new Query<>(TestAsset.class, List.of(new Condition("color", Operator.EQUALS, "blue")), 0);

      List<TestAsset> results = executor.execute(query);

      assertTrue(results.isEmpty());
    }

    @Test
    void execute_deserializes_results_correctly() {
      String assetJson = "{\"color\":\"blue\",\"size\":5,\"owner\":\"Tomoko\"}";
      given(stub.getQueryResult(anyString()))
          .willReturn(singleResultQueryResults("key1", assetJson));

      Query<TestAsset> query =
          new Query<>(TestAsset.class, List.of(new Condition("color", Operator.EQUALS, "blue")), 0);

      List<TestAsset> results = executor.execute(query);

      assertEquals(1, results.size());
      TestAsset asset = results.get(0);
      assertEquals("blue", asset.color());
      assertEquals(5, asset.size());
      assertEquals("Tomoko", asset.owner());
    }
  }

  // ── Fluent API Integration Test (Builder → Executor) ─────────────────────

  @Nested
  class fluent_api_integration {

    @Test
    void full_dsl_chain_executes_end_to_end() {
      given(stub.getQueryResult(anyString())).willReturn(emptyQueryResults());

      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      // This is the exact API from the requirements:
      // registry.query(Asset.class)
      //     .where("color").is("blue")
      //     .and("size").greaterThan(10)
      //     .limit(10)
      //     .execute();
      List<TestAsset> results =
          builder.where("color").is("blue").and("size").greaterThan(10).limit(10).execute();

      assertNotNull(results);
      assertTrue(results.isEmpty());

      // Verify the stub was called with valid JSON
      ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
      then(stub).should().getQueryResult(captor.capture());

      String json = captor.getValue();
      assertTrue(json.contains("\"selector\""));
      assertTrue(json.contains("\"color\":\"blue\""));
      assertTrue(json.contains("\"$gt\":10"));
      assertTrue(json.contains("\"limit\":10"));
    }
  }

  // ── Test Helpers ─────────────────────────────────────────────────────────

  private static QueryResultsIterator<KeyValue> emptyQueryResults() {
    return new QueryResultsIterator<>() {
      @Override
      public void close() {}

      @Override
      public @Nonnull Iterator<KeyValue> iterator() {
        return Collections.emptyIterator();
      }
    };
  }

  private static QueryResultsIterator<KeyValue> singleResultQueryResults(
      final String key, final String jsonValue) {
    return new QueryResultsIterator<>() {
      private boolean consumed = false;

      @Override
      public void close() {}

      @Override
      public @Nonnull Iterator<KeyValue> iterator() {
        return new Iterator<>() {
          @Override
          public boolean hasNext() {
            return !consumed;
          }

          @Override
          public KeyValue next() {
            if (consumed) {
              throw new NoSuchElementException();
            }
            consumed = true;
            return new KeyValue() {
              @Override
              public String getKey() {
                return key;
              }

              @Override
              public byte[] getValue() {
                return jsonValue.getBytes();
              }

              @Override
              public String getStringValue() {
                return jsonValue;
              }
            };
          }
        };
      }
    };
  }
}
