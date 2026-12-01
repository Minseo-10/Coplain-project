package com.coplain.problem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

class ProblemServiceTests {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void findAllReturnsSampleProblemsInOrder() {
        List<Problem> problems = catalogService().findAll();

        assertEquals(List.of(1L, 2L), problems.stream().map(Problem::id).toList());
    }

    @Test
    void findByIdReturnsMatchingProblem() {
        Problem problem = catalogService().findById(2L).orElseThrow();

        assertEquals(2L, problem.id());
    }

    @Test
    void findByIdReturnsEmptyForUnknownId() {
        assertTrue(catalogService().findById(999L).isEmpty());
    }

    @Test
    void findByFormatAndDifficultyReturnsProblemsMatchingBoth() {
        List<Problem> problems = catalogService().findByFormatAndDifficulty("과제형", "Standard");

        assertEquals(List.of(2L), problems.stream().map(Problem::id).toList());
    }

    @Test
    void findByFormatAndDifficultyReturnsEmptyWhenNoProblemMatchesBoth() {
        List<Problem> problems = catalogService().findByFormatAndDifficulty("알고리즘형", "Standard");

        assertTrue(problems.isEmpty());
    }

    @Test
    void loadsDetailsAndExampleOutputsForPackagedProblems() {
        ProblemService service = catalogService();
        Problem.Details algorithmDetails = service.findById(1L).orElseThrow().details();
        Problem.Details taskDetails = service.findById(2L).orElseThrow().details();

        assertNotNull(algorithmDetails);
        assertNotNull(taskDetails);
        assertEquals("1 4", algorithmDetails.examples().getFirst().output());
        assertEquals("첫 메모\n두 번째 메모", taskDetails.examples().getFirst().output());
    }

    @Test
    void loadsProblemWithoutDetails() {
        ByteArrayResource resource = new ByteArrayResource("""
                [{"id": 42, "title": "메타데이터 문제", "format": "알고리즘형", "difficulty": "Basic"}]
                """.getBytes(StandardCharsets.UTF_8));

        Problem problem = new ProblemService(jsonMapper, resource).findById(42L).orElseThrow();

        assertEquals("메타데이터 문제", problem.title());
        assertNull(problem.details());
    }

    @Test
    void rejectsMalformedCatalogJson() {
        ByteArrayResource resource = new ByteArrayResource("[{".getBytes(StandardCharsets.UTF_8));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> new ProblemService(jsonMapper, resource));

        assertTrue(exception.getMessage().contains("읽을 수 없습니다"));
    }

    @Test
    void rejectsCatalogWithDuplicateProblemIds() {
        ByteArrayResource resource = new ByteArrayResource("""
                [
                  {"id": 1, "title": "문제 하나", "format": "알고리즘형", "difficulty": "Basic"},
                  {"id": 1, "title": "문제 둘", "format": "과제형", "difficulty": "Standard"}
                ]
                """.getBytes(StandardCharsets.UTF_8));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> new ProblemService(jsonMapper, resource));

        assertTrue(exception.getMessage().contains("중복"));
    }

    private ProblemService catalogService() {
        return new ProblemService(jsonMapper, new ClassPathResource("problems/catalog.json"));
    }
}
