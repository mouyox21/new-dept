package com.debtcollector.bff.module.referentiel.service;

import com.debtcollector.bff.module.referentiel.dto.AgenceDto;
import com.debtcollector.bff.module.referentiel.dto.DeviseDto;
import com.debtcollector.bff.module.referentiel.dto.EntiteDto;
import com.debtcollector.bff.module.referentiel.dto.TypeClienteleDto;
import com.debtcollector.bff.module.referentiel.dto.SegmentDto;

import java.util.List;

public interface IReferentielService {
    List<EntiteDto> getAllEntites();
    List<AgenceDto> getAllAgences();
    List<DeviseDto> getAllDevises();
    List<TypeClienteleDto> getAllTypeClienteles();
    List<SegmentDto> getAllSegments();
}
