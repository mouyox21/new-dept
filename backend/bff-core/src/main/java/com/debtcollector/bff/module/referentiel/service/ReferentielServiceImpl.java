package com.debtcollector.bff.module.referentiel.service;

import com.debtcollector.bff.module.referentiel.dto.AgenceDto;
import com.debtcollector.bff.module.referentiel.dto.DeviseDto;
import com.debtcollector.bff.module.referentiel.dto.EntiteDto;
import com.debtcollector.bff.module.referentiel.dto.TypeClienteleDto;
import com.debtcollector.bff.module.referentiel.dto.SegmentDto;
import com.debtcollector.bff.module.referentiel.repository.AgenceRepository;
import com.debtcollector.bff.module.referentiel.repository.DeviseRepository;
import com.debtcollector.bff.module.referentiel.repository.EntiteRepository;
import com.debtcollector.bff.module.referentiel.repository.TypeClienteleRepository;
import com.debtcollector.bff.module.referentiel.repository.SegmentRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReferentielServiceImpl implements IReferentielService {

    private final EntiteRepository entiteRepository;
    private final AgenceRepository agenceRepository;
    private final DeviseRepository deviseRepository;
    private final TypeClienteleRepository typeClienteleRepository;
    private final SegmentRepository segmentRepository;
    private final ModelMapper modelMapper;

    @Override
    public List<EntiteDto> getAllEntites() {
        return entiteRepository.findAll().stream()
                .map(e -> modelMapper.map(e, EntiteDto.class))
                .toList();
    }

    @Override
    public List<AgenceDto> getAllAgences() {
        return agenceRepository.findAll().stream()
                .map(a -> {
                    AgenceDto dto = modelMapper.map(a, AgenceDto.class);
                    if (a.getEntite() != null) {
                        dto.setEntiteId(a.getEntite().getId());
                        dto.setEntiteLibelle(a.getEntite().getLibelle());
                    }
                    return dto;
                })
                .toList();
    }

    @Override
    public List<DeviseDto> getAllDevises() {
        return deviseRepository.findAll().stream()
                .map(d -> modelMapper.map(d, DeviseDto.class))
                .toList();
    }

    @Override
    public List<TypeClienteleDto> getAllTypeClienteles() {
        return typeClienteleRepository.findAll().stream()
                .map(t -> modelMapper.map(t, TypeClienteleDto.class))
                .toList();
    }

    @Override
    public List<SegmentDto> getAllSegments() {
        return segmentRepository.findAll().stream()
                .map(s -> modelMapper.map(s, SegmentDto.class))
                .toList();
    }
}
