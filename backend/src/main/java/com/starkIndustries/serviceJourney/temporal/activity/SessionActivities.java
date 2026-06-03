package com.starkIndustries.serviceJourney.temporal.activity;

import java.util.Map;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;


@ActivityInterface
public interface SessionActivities {



  @ActivityMethod
  void createSession(String sessionId, String userId);

  @ActivityMethod
  void executeWorkflow(
      String workflowName,
      String stateName,
      String eventType,
      Map<String, Object> workflowData);

}