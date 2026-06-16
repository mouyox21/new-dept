package com.debtcollector.bff.module.dossier.service;

import com.amazonaws.services.s3.AmazonS3;
import com.debtcollector.bff.module.client.repository.PersonneRepository;
import com.debtcollector.bff.module.dossier.dto.*;
import com.debtcollector.bff.module.dossier.entity.Dossier;
import com.debtcollector.bff.module.dossier.entity.DossierStatut;
import com.debtcollector.bff.module.dossier.repository.*;
import com.debtcollector.bff.module.referentiel.repository.DeviseRepository;
import com.debtcollector.bff.module.referentiel.repository.SegmentRepository;
import com.debtcollector.bff.module.referentiel.repository.TypeClienteleRepository;
import com.debtcollector.bff.shared.audit.AuditLogRepository;
import com.debtcollector.bff.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DossierServiceTest {

    @Mock private DossierRepository dossierRepository;
    @Mock private CreditRepository creditRepository;
    @Mock private GarantieRepository garantieRepository;
    @Mock private PieceJointeRepository pieceJointeRepository;
    @Mock private PersonneRepository personneRepository;
    @Mock private TypeClienteleRepository typeClienteleRepository;
    @Mock private SegmentRepository segmentRepository;
    @Mock private DeviseRepository deviseRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private AmazonS3 amazonS3;
    
    private ModelMapper modelMapper;
    private DossierServiceImpl dossierService;

    @BeforeEach
    void setUp() {
        modelMapper = new ModelMapper();
        dossierService = new DossierServiceImpl(
                dossierRepository,
                creditRepository,
                garantieRepository,
                pieceJointeRepository,
                personneRepository,
                typeClienteleRepository,
                segmentRepository,
                deviseRepository,
                auditLogRepository,
                modelMapper,
                amazonS3
        );
    }

    @Test
    void testGetDossierByIdSuccess() {
        Dossier dossier = new Dossier();
        dossier.setId(1L);
        dossier.setNumeroDossier("DOS-001");
        dossier.setStatut(DossierStatut.NOUVEAU);

        when(dossierRepository.findById(1L)).thenReturn(Optional.of(dossier));

        DossierDto result = dossierService.getDossierById(1L);

        assertNotNull(result);
        assertEquals("DOS-001", result.getNumeroDossier());
        assertEquals("NOUVEAU", result.getStatut());
        verify(dossierRepository, times(1)).findById(1L);
    }

    @Test
    void testGetDossierByIdNotFound() {
        when(dossierRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> dossierService.getDossierById(99L));
        verify(dossierRepository, times(1)).findById(99L);
    }

    @Test
    void testChangeStatutSuccess() {
        Dossier dossier = new Dossier();
        dossier.setId(1L);
        dossier.setNumeroDossier("DOS-001");
        dossier.setStatut(DossierStatut.NOUVEAU);

        when(dossierRepository.findById(1L)).thenReturn(Optional.of(dossier));
        when(dossierRepository.save(any(Dossier.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DossierDto result = dossierService.changeStatut(1L, "EN_COURS");

        assertNotNull(result);
        assertEquals("EN_COURS", result.getStatut());
        verify(dossierRepository, times(1)).findById(1L);
        verify(dossierRepository, times(1)).save(any(Dossier.class));
    }

    @Test
    void testDeleteDossierSuccess() {
        Dossier dossier = new Dossier();
        dossier.setId(1L);

        when(dossierRepository.findById(1L)).thenReturn(Optional.of(dossier));
        doNothing().when(dossierRepository).delete(dossier);

        dossierService.deleteDossier(1L);

        verify(dossierRepository, times(1)).findById(1L);
        verify(dossierRepository, times(1)).delete(dossier);
    }
}
