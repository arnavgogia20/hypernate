/* SPDX-License-Identifier: Apache-2.0 */
package hu.bme.mit.ftsrg.hypernate.query;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator.ReplaceUnderscores;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests for the Builder layer ({@link QueryBuilder} and {@link ConditionBuilder}).
 *
 * <p>These tests verify that the fluent API correctly builds the {@link Query} AST without
 * involving JSON generation or stub execution.
 */
@DisplayNameGeneration(ReplaceUnderscores.class)
@ExtendWith(MockitoExtension.class)
class QueryBuilderTest {

  @Mock private QueryExecutor executor;

  /** A simple test entity type. */
  private record TestAsset(String color, int size, String owner) {}

  @Nested
  class when_building_a_single_equals_condition {

    @Test
    void where_color_is_blue_produces_correct_condition() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      Query<TestAsset> query = builder.where("color").is("blue").build();

      assertEquals(1, query.getConditions().size());
      Condition condition = query.getConditions().get(0);
      assertEquals("color", condition.field());
      assertEquals(Operator.EQUALS, condition.operator());
      assertEquals("blue", condition.value());
    }
  }

  @Nested
  class when_building_a_single_greater_than_condition {

    @Test
    void where_size_greaterThan_10_produces_correct_condition() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      Query<TestAsset> query = builder.where("size").greaterThan(10).build();

      assertEquals(1, query.getConditions().size());
      Condition condition = query.getConditions().get(0);
      assertEquals("size", condition.field());
      assertEquals(Operator.GREATER_THAN, condition.operator());
      assertEquals(10, condition.value());
    }
  }

  @Nested
  class when_building_a_single_less_than_condition {

    @Test
    void where_size_lessThan_100_produces_correct_condition() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      Query<TestAsset> query = builder.where("size").lessThan(100).build();

      assertEquals(1, query.getConditions().size());
      Condition condition = query.getConditions().get(0);
      assertEquals("size", condition.field());
      assertEquals(Operator.LESS_THAN, condition.operator());
      assertEquals(100, condition.value());
    }
  }

  @Nested
  class when_building_multiple_conditions {

    @Test
    void chained_where_and_produces_two_conditions() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      Query<TestAsset> query =
          builder.where("color").is("blue").and("size").greaterThan(10).build();

      List<Condition> conditions = query.getConditions();
      assertEquals(2, conditions.size());

      // First condition: color = "blue"
      assertEquals("color", conditions.get(0).field());
      assertEquals(Operator.EQUALS, conditions.get(0).operator());
      assertEquals("blue", conditions.get(0).value());

      // Second condition: size > 10
      assertEquals("size", conditions.get(1).field());
      assertEquals(Operator.GREATER_THAN, conditions.get(1).operator());
      assertEquals(10, conditions.get(1).value());
    }

    @Test
    void three_conditions_with_mixed_operators() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      Query<TestAsset> query =
          builder
              .where("color")
              .is("blue")
              .and("size")
              .greaterThan(10)
              .and("size")
              .lessThan(100)
              .build();

      List<Condition> conditions = query.getConditions();
      assertEquals(3, conditions.size());
      assertEquals(Operator.EQUALS, conditions.get(0).operator());
      assertEquals(Operator.GREATER_THAN, conditions.get(1).operator());
      assertEquals(Operator.LESS_THAN, conditions.get(2).operator());
    }
  }

  @Nested
  class when_setting_limit {

    @Test
    void limit_is_stored_correctly() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      Query<TestAsset> query = builder.where("color").is("blue").limit(10).build();

      assertEquals(10, query.getLimit());
      assertTrue(query.hasLimit());
    }

    @Test
    void no_limit_defaults_to_zero() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      Query<TestAsset> query = builder.where("color").is("blue").build();

      assertEquals(0, query.getLimit());
      assertFalse(query.hasLimit());
    }

    @Test
    void negative_limit_throws_exception() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      assertThrows(IllegalArgumentException.class, () -> builder.limit(-1));
    }

    @Test
    void zero_limit_throws_exception() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      assertThrows(IllegalArgumentException.class, () -> builder.limit(0));
    }
  }

  @Nested
  class when_building_full_chain {

    @Test
    void full_chain_produces_correct_query_ast() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      Query<TestAsset> query =
          builder.where("color").is("blue").and("size").greaterThan(10).limit(10).build();

      // Verify entity type
      assertEquals(TestAsset.class, query.getEntityType());

      // Verify conditions
      assertEquals(2, query.getConditions().size());

      // Verify limit
      assertEquals(10, query.getLimit());
      assertTrue(query.hasLimit());
    }
  }

  @Nested
  class when_query_is_immutable {

    @Test
    void conditions_list_is_unmodifiable() {
      QueryBuilder<TestAsset> builder = new QueryBuilder<>(TestAsset.class, executor);

      Query<TestAsset> query = builder.where("color").is("blue").build();

      assertThrows(
          UnsupportedOperationException.class,
          () -> query.getConditions().add(new Condition("hack", Operator.EQUALS, "x")));
    }
  }

  @Nested
  class when_condition_validation {

    @Test
    void null_field_throws_exception() {
      assertThrows(IllegalArgumentException.class, () -> new Condition(null, Operator.EQUALS, "x"));
    }

    @Test
    void blank_field_throws_exception() {
      assertThrows(IllegalArgumentException.class, () -> new Condition("", Operator.EQUALS, "x"));
    }

    @Test
    void null_operator_throws_exception() {
      assertThrows(IllegalArgumentException.class, () -> new Condition("field", null, "x"));
    }

    @Test
    void null_value_throws_exception() {
      assertThrows(
          IllegalArgumentException.class, () -> new Condition("field", Operator.EQUALS, null));
    }
  }
}
