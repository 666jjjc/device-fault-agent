package com.dms.faultagent.llm;

public class ToolDefinition {

    private final String name;
    private final String description;
    private final String parametersJsonSchema;

    public ToolDefinition(String name, String description, String parametersJsonSchema) {
        this.name = name;
        this.description = description;
        this.parametersJsonSchema = parametersJsonSchema;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getParametersJsonSchema() {
        return parametersJsonSchema;
    }
}
