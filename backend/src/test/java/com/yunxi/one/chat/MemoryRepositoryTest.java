package com.yunxi.one.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.chat.dto.MemoryHit;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MemoryRepositoryTest {

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Test
    void recallsRecentMemoriesEvenWhenEmbeddingIsUnavailable() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        ResultSet older = resultSet(10L, "较早记忆", null);
        ResultSet newer = resultSet(11L, "较新记忆", null);
        doAnswer(invocation -> {
            RowMapper mapper = invocation.getArgument(1);
            return List.of(mapper.mapRow(older, 0), mapper.mapRow(newer, 1));
        }).when(jdbcTemplate).query(anyString(), any(RowMapper.class), any(Object[].class));

        MemoryRepository repository = new MemoryRepository(jdbcTemplate, new ObjectMapper());
        List<MemoryHit> hits = repository.recall(1L, 2L, List.of(), 10);

        assertThat(hits).extracting(MemoryHit::getContent)
                .containsExactly("较新记忆", "较早记忆");
        verify(jdbcTemplate).query(anyString(), any(RowMapper.class), eq(1L), eq(2L), eq(200));
    }

    private ResultSet resultSet(long id, String content, String embeddingJson) throws Exception {
        ResultSet resultSet = mock(ResultSet.class);
        org.mockito.Mockito.when(resultSet.getLong("id")).thenReturn(id);
        org.mockito.Mockito.when(resultSet.getString("content")).thenReturn(content);
        org.mockito.Mockito.when(resultSet.getString("embedding_json")).thenReturn(embeddingJson);
        return resultSet;
    }
}
