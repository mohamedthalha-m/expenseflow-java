package com.thalha.expenseflow.config;

import com.thalha.expenseflow.entity.Category;
import com.thalha.expenseflow.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final CategoryRepository repository;

    public DataSeeder(CategoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        List<String> names = List.of("Food", "Transport", "Shopping", "Bills",
                "Health", "Entertainment", "Education", "Other");

        for (String name : names) {
            if (!repository.existsByName(name)) {      // don't add twice
                Category category = new Category();
                category.setName(name);
                category.setPreset(true);
                repository.save(category);
            }
        }
    }
}