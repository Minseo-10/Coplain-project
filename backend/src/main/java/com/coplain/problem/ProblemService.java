package com.coplain.problem;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ProblemService {

    private static final Set<String> FORMATS = Set.of("알고리즘형", "과제형");
    private static final Set<String> DIFFICULTIES = Set.of("Basic", "Standard");

    private final List<Problem> problems;

    public ProblemService(JsonMapper jsonMapper, @Value("classpath:problems/catalog.json") Resource catalogResource) {
        try (InputStream input = catalogResource.getInputStream()) {
            List<Problem> catalog = jsonMapper.readValue(input, new TypeReference<List<Problem>>() {});
            problems = validateCatalog(catalog);
        } catch (IOException | JacksonException exception) {
            throw new IllegalStateException(
                    "문제 초기 데이터를 읽을 수 없습니다. " + catalogResource.getDescription(), exception);
        }
    }

    public Optional<Problem> findById(long id) {
        for (Problem problem : problems) {
            if (problem.id() == id) {
                return Optional.of(problem);
            }
        }
        return Optional.empty();
    }

    public List<Problem> findAll() {
        return problems;
    }

    public List<Problem> findByFormatAndDifficulty(String format, String difficulty) {
        List<Problem> matches = new ArrayList<>();
        for (Problem problem : problems) {
            if (problem.format().equals(format) && problem.difficulty().equals(difficulty)) {
                matches.add(problem);
            }
        }
        return List.copyOf(matches);
    }

    private static List<Problem> validateCatalog(List<Problem> catalog) {
        if (catalog == null) {
            throw new IllegalStateException("문제 목록은 JSON 배열이어야 합니다.");
        }

        Set<Long> ids = new HashSet<>();
        for (Problem problem : catalog) {
            if (problem == null || problem.id() <= 0
                    || problem.title() == null || problem.title().isBlank()
                    || problem.format() == null || !FORMATS.contains(problem.format())
                    || problem.difficulty() == null || !DIFFICULTIES.contains(problem.difficulty())) {
                throw new IllegalStateException("문제 데이터에 유효한 ID, 제목, 형식, 난이도가 필요합니다.");
            }
            if (!ids.add(problem.id())) {
                throw new IllegalStateException("문제 ID가 중복되었습니다. ID " + problem.id());
            }
        }
        return List.copyOf(catalog);
    }
}
