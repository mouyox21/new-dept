package com.debtcollector.bff.module.workflow.service;

import com.debtcollector.bff.module.workflow.rules.SegmentationFact;

public interface IRulesService {
    SegmentationFact evaluateSegmentation(SegmentationFact fact);
}
