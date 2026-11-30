package com.moewadeul.basecamp.lifecycle;

record BasecampReviseCommand(
        String title, String description, BasecampOpenCommand.JoinConditionCommand joinCondition, Integer capacity) {}
