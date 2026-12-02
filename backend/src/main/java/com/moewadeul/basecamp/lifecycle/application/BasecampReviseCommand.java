package com.moewadeul.basecamp.lifecycle.application;

public record BasecampReviseCommand(
        String title, String description, BasecampOpenCommand.JoinConditionCommand joinCondition, Integer capacity) {}
