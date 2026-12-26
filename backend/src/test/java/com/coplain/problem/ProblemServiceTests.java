package com.coplain.problem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.coplain.problem.Problem.Difficulty;
import com.coplain.problem.Problem.Format;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

class ProblemServiceTests {

    private static final String DETAILS = """
            {
              "description": "문자열을 한 줄씩 출력하세요.",
              "constraints": ["문자열은 두 개입니다."],
              "inputFormat": "공백으로 구분한 문자열 두 개",
              "outputFormat": "한 줄에 하나씩 출력",
              "examples": [{"input": "하나 둘", "output": "하나\\n둘"}]
            }
            """;

    private static final String QUERY_CATALOG = """
            [
              {"id": 30, "title": "문제 A", "format": "ASSIGNMENT", "difficulty": "STANDARD", "details": %s},
              {"id": 10, "title": "문제 B", "format": "ASSIGNMENT", "difficulty": "BASIC", "details": %s},
              {"id": 20, "title": "문제 C", "format": "ALGORITHM", "difficulty": "STANDARD", "details": %s},
              {"id": 40, "title": "문제 D", "format": "ASSIGNMENT", "difficulty": "STANDARD", "details": %s}
            ]
            """.formatted(DETAILS, DETAILS, DETAILS, DETAILS);

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void findAllPreservesCatalogOrder() {
        List<Problem> problems = serviceFromJson(QUERY_CATALOG).findAll();

        assertEquals(List.of(30L, 10L, 20L, 40L), problems.stream().map(Problem::id).toList());
    }

    @Test
    void callersCannotModifyQueryResults() {
        ProblemService service = serviceFromJson(QUERY_CATALOG);
        List<Problem> all = service.findAll();
        List<Problem> matches = service.findByFormatAndDifficulty(Format.ASSIGNMENT, Difficulty.STANDARD);

        assertThrows(UnsupportedOperationException.class, all::clear);
        assertThrows(UnsupportedOperationException.class, matches::clear);
    }

    @Test
    void findByIdReturnsMatchingProblem() {
        Problem problem = serviceFromJson(QUERY_CATALOG).findById(10L).orElseThrow();

        assertEquals(10L, problem.id());
        assertEquals("문제 B", problem.title());
        assertEquals(Format.ASSIGNMENT, problem.format());
        assertEquals(Difficulty.BASIC, problem.difficulty());
    }

    @Test
    void findByIdReturnsEmptyForUnknownId() {
        assertTrue(serviceFromJson(QUERY_CATALOG).findById(999L).isEmpty());
    }

    @Test
    void findByFormatAndDifficultyReturnsProblemsMatchingBoth() {
        List<Problem> problems = serviceFromJson(QUERY_CATALOG)
                .findByFormatAndDifficulty(Format.ASSIGNMENT, Difficulty.STANDARD);

        assertEquals(List.of(30L, 40L), problems.stream().map(Problem::id).toList());
    }

    @Test
    void findByFormatAndDifficultyReturnsEmptyWhenNoProblemMatchesBoth() {
        List<Problem> problems = serviceFromJson(QUERY_CATALOG)
                .findByFormatAndDifficulty(Format.ALGORITHM, Difficulty.BASIC);

        assertTrue(problems.isEmpty());
    }

    @Test
    void loadsNonEmptyPackagedCatalog() {
        ProblemService service = new ProblemService(jsonMapper, new ClassPathResource("problems/catalog.json"));

        assertFalse(service.findAll().isEmpty());
    }

    @Test
    void loadsDetailsAndPreservesExampleLineBreaks() {
        Problem.Details details = serviceFromJson(QUERY_CATALOG).findById(20L).orElseThrow().details();

        assertEquals(List.of("문자열은 두 개입니다."), details.constraints());
        assertEquals(List.of(new Problem.Example("하나 둘", "하나\n둘")), details.examples());
    }

    @Test
    void rejectsMissingDetails() {
        String catalog = """
                [{"id": 42, "title": "문제", "format": "ALGORITHM", "difficulty": "BASIC"}]
                """;

        assertThrows(IllegalStateException.class, () -> serviceFromJson(catalog));
    }

    @Test
    void rejectsNullDetails() {
        String catalog = """
                [{"id": 42, "title": "문제", "format": "ALGORITHM", "difficulty": "BASIC", "details": null}]
                """;

        assertThrows(IllegalStateException.class, () -> serviceFromJson(catalog));
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            "알고리즘형", "BASIC"
            "ALGORITHM", "Standard"
            "UNKNOWN", "BASIC"
            "ALGORITHM", "HARD"
            null, "BASIC"
            "ALGORITHM", null
            0, "BASIC"
            "ALGORITHM", 1
            "0", "BASIC"
            "ALGORITHM", "1"
            """)
    void rejectsInvalidFormatOrDifficulty(String formatJson, String difficultyJson) {
        String catalog = """
                [{"id": 42, "title": "문제", "format": %s, "difficulty": %s, "details": %s}]
                """.formatted(formatJson, difficultyJson, DETAILS);

        assertThrows(IllegalStateException.class, () -> serviceFromJson(catalog));
    }

    @Test
    void rejectsMalformedCatalogJson() {
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> serviceFromJson("[{"));

        assertTrue(exception.getMessage().contains("읽을 수 없습니다"));
    }

    @Test
    void rejectsCatalogWithDuplicateProblemIds() {
        String catalog = """
                [
                  {"id": 1, "title": "문제 하나", "format": "ALGORITHM", "difficulty": "BASIC", "details": %s},
                  {"id": 1, "title": "문제 둘", "format": "ASSIGNMENT", "difficulty": "STANDARD", "details": %s}
                ]
                """.formatted(DETAILS, DETAILS);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> serviceFromJson(catalog));

        assertTrue(exception.getMessage().contains("중복"));
    }

    private ProblemService serviceFromJson(String catalog) {
        return new ProblemService(jsonMapper, new ByteArrayResource(catalog.getBytes(StandardCharsets.UTF_8)));
    }
}
