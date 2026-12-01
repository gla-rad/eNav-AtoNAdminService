/*
 * Copyright (c) 2024 GLA Research and Development Directorate
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.grad.eNav.atonAdminService.controllers;

import lombok.extern.slf4j.Slf4j;
import org.grad.eNav.atonAdminService.components.DomainDtoMapper;
import org.grad.eNav.atonAdminService.models.domain.s201.AidsToNavigation;
import org.grad.eNav.atonAdminService.models.domain.s201.FeatureName;
import org.grad.eNav.atonAdminService.models.domain.s201.S201AtonTypes;
import org.grad.eNav.atonAdminService.models.domain.s201.S201Dataset;
import org.grad.eNav.atonAdminService.models.dtos.datatables.DtPage;
import org.grad.eNav.atonAdminService.models.dtos.datatables.DtPagingRequest;
import org.grad.eNav.atonAdminService.models.dtos.s201.AidsToNavigationDetailsDto;
import org.grad.eNav.atonAdminService.models.dtos.s201.AidsToNavigationDto;
import org.grad.eNav.atonAdminService.models.dtos.s201.AidsToNavigationMapEntryDto;
import org.grad.eNav.atonAdminService.models.dtos.s201.FeatureNameDto;
import org.grad.eNav.atonAdminService.services.AidsToNavigationService;
import org.grad.eNav.atonAdminService.services.DatasetService;
import org.grad.eNav.atonAdminService.utils.AtonAttributeUtils;
import org.grad.eNav.atonAdminService.utils.GeometryJSONConverter;
import org.grad.eNav.atonAdminService.utils.HeaderUtil;
import org.locationtech.jts.geom.Geometry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * REST controller for managing Aids to Navigation.
 *
 * @author Nikolaos Vastardis (email: Nikolaos.Vastardis@gla-rad.org)
 */
@RestController
@RequestMapping("/api/atons")
@Slf4j
public class AidsToNavigationController {

    /**
     * The Aids to Navigation Service.
     */
    @Autowired
    AidsToNavigationService aidsToNavigationService;

    /**
     * The Dataset Service.
     */
    @Autowired
    DatasetService datasetService;

    /**
     * Object Mapper from Domain to DTO.
     */
    @Autowired
    DomainDtoMapper<AidsToNavigation, AidsToNavigationDto> aidsToNavigationToDtoMapper;

    /**
     * GET /api/atons/list : Returns a full list of the current Aids to
     * navigation that match the provided criteria.
     *
     * @param idCode the Aids to Navigation number
     * @param geometry the geometry for AtoN message filtering
     * @param startDate the start date for AtoN message filtering
     * @param endDate the end date for AtoN message filtering
     * @return the ResponseEntity with status 200 (OK) and the list of stations in body
     */
    @GetMapping(value="/list", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<AidsToNavigationDto>> getListOfAidsToNavigation(@RequestParam("idCode") Optional<String> idCode,
                                                                               @RequestParam("geometry") Optional<Geometry> geometry,
                                                                               @RequestParam("startDate") Optional<LocalDateTime> startDate,
                                                                               @RequestParam("endDate") Optional<LocalDateTime> endDate) {
        log.debug("REST request to get list of Aids to Navigation");
        idCode.ifPresent(v -> log.debug("Aids to Navigation ID code specified as: {}", idCode));
        geometry.ifPresent(v -> log.debug("Aids to Navigation geometry specified as: {}", GeometryJSONConverter.convertFromGeometry(v).toString()));
        startDate.ifPresent(v -> log.debug("Aids to Navigation start date specified as: {}", startDate));
        endDate.ifPresent(v -> log.debug("Aids to Navigation end date specified as: {}", endDate));
        Page<AidsToNavigation> atonPage = this.aidsToNavigationService.findAll(
                idCode.orElse(null),
                geometry.orElse(null),
                startDate.orElse(null),
                endDate.orElse(null),
                PageRequest.of(0, Integer.MAX_VALUE)
        );
        return ResponseEntity.ok()
                .body(this.aidsToNavigationToDtoMapper.convertToList(atonPage.getContent(), AidsToNavigationDto.class));
    }

    /**
     * GET /api/atons : Returns a paged list of all current Aids to navigation.
     *
     * @param idCode the Aids to Navigation number
     * @param geometry the geometry for AtoN message filtering
     * @param startDate the start date for AtoN message filtering
     * @param endDate the end date for AtoN message filtering
     * @param pageable the pagination information
     * @return the ResponseEntity with status 200 (OK) and the list of stations in body
     */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<AidsToNavigationDto>> getAidsToNavigation(@RequestParam("idCode") Optional<String> idCode,
                                                                         @RequestParam("geometry") Optional<Geometry> geometry,
                                                                         @RequestParam("startDate") Optional<LocalDateTime> startDate,
                                                                         @RequestParam("endDate") Optional<LocalDateTime> endDate,
                                                                         Pageable pageable) {
        log.debug("REST request to get page of Aids to Navigation");
        idCode.ifPresent(v -> log.debug("Aids to Navigation ID code specified as: {}", idCode));
        geometry.ifPresent(v -> log.debug("Aids to Navigation geometry specified as: {}", GeometryJSONConverter.convertFromGeometry(v).toString()));
        startDate.ifPresent(v -> log.debug("Aids to Navigation start date specified as: {}", startDate));
        endDate.ifPresent(v -> log.debug("Aids to Navigation end date specified as: {}", endDate));
        Page<AidsToNavigation> atonPage = this.aidsToNavigationService.findAll(
                idCode.orElse(null),
                geometry.orElse(null),
                startDate.orElse(null),
                endDate.orElse(null),
                pageable
        );
        return ResponseEntity.ok()
                .body(this.aidsToNavigationToDtoMapper.convertToPage(atonPage, AidsToNavigationDto.class));
    }

    /**
     * POST /api/atons/dt : Returns a paged list of all current Aids to
     * Navigation for the datatables front-end.
     *
     * @param dtPagingRequest the datatables paging request
     * @return the ResponseEntity with status 200 (OK) and the list of stations in body
     */
    @PostMapping(value = "/dt", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<DtPage<AidsToNavigationDto>> getAidsToNavigationForDatatables(@RequestBody DtPagingRequest dtPagingRequest) {
        log.debug("REST request to get page of Aids to Navigation for datatables");
        Page<AidsToNavigation> atonPage = this.aidsToNavigationService.handleDatatablesPagingRequest(
                dtPagingRequest
        );
        return ResponseEntity.ok()
                .body(this.aidsToNavigationToDtoMapper.convertToDtPage(atonPage, dtPagingRequest, AidsToNavigationDto.class));
    }

    /**
     * GET /api/atons/map : Returns a slim list of the Aids to Navigation to be
     * plotted onto a chart.
     * <p/>
     * The entries returned by this operation omit the generated S-201
     * representation of each feature, which makes the response small enough to
     * cover a whole dataset in a single request. The area of interest can be
     * provided either directly as a geometry, or indirectly as the UUID of a
     * dataset whose own coverage is then used.
     *
     * @param datasetUuid the UUID of the dataset whose area should be covered
     * @param geometry the geometry for the Aids to Navigation filtering
     * @param maxItems the maximum number of entries to be returned
     * @return the ResponseEntity with status 200 (OK) and the list of Aids to Navigation in body
     */
    @GetMapping(value = "/map", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<AidsToNavigationMapEntryDto>> getAidsToNavigationForMap(@RequestParam("datasetUuid") Optional<UUID> datasetUuid,
                                                                                       @RequestParam("geometry") Optional<Geometry> geometry,
                                                                                       @RequestParam(value = "maxItems", defaultValue = "5000") int maxItems) {
        log.debug("REST request to get the Aids to Navigation for the chart view");
        datasetUuid.ifPresent(v -> log.debug("Aids to Navigation dataset specified as: {}", v));
        geometry.ifPresent(v -> log.debug("Aids to Navigation geometry specified as: {}", GeometryJSONConverter.convertFromGeometry(v).toString()));

        // A dataset selection narrows the search down to its own coverage
        final Geometry searchArea = geometry
                .or(() -> datasetUuid.map(this.datasetService::findOne).map(S201Dataset::getGeometry))
                .orElse(null);

        // And look the matching Aids to Navigation up
        final Page<AidsToNavigation> atonPage = this.aidsToNavigationService.findAll(
                null,
                searchArea,
                null,
                null,
                PageRequest.of(0, Math.max(1, maxItems))
        );

        return ResponseEntity.ok()
                .body(atonPage.getContent()
                        .stream()
                        .map(this::toMapEntry)
                        .collect(Collectors.toList()));
    }

    /**
     * GET /api/atons/{id}/details : Returns the type specific description of
     * one Aid to Navigation.
     * <p/>
     * Which attributes an Aid to Navigation carries depends entirely on its
     * S-201 type, so rather than a fixed set of fields this operation returns
     * the groups of attributes that actually apply to it - the colour and the
     * shape of a buoy, the characteristic of a light, the Morse group of a
     * racon - together with the same description of the equipment it carries.
     * The chart view requests this only for the feature the user clicked on,
     * which is what keeps the {@link #getAidsToNavigationForMap} response slim
     * enough to cover a whole dataset.
     *
     * @param id the ID of the Aids to Navigation to be described
     * @return the ResponseEntity with status 200 (OK) and the description in body
     */
    @GetMapping(value = "/{id}/details", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AidsToNavigationDetailsDto> getAidsToNavigationDetails(@PathVariable BigInteger id) {
        log.debug("REST request to get the details of the Aids to Navigation : {}", id);

        final AidsToNavigation aidsToNavigation = this.aidsToNavigationService.findOne(id);

        final AidsToNavigationDetailsDto details = new AidsToNavigationDetailsDto();
        details.setId(aidsToNavigation.getId());
        details.setIdCode(aidsToNavigation.getIdCode());
        details.setAtonType(S201AtonTypes.fromLocalClass(aidsToNavigation.getClass()).getDescription());
        details.setAttributeGroups(AtonAttributeUtils.attributesOf(aidsToNavigation));

        return ResponseEntity.ok().body(details);
    }

    /**
     * DELETE /api/atons/{id} : Delete the "id" Aids to Navigation.
     *
     * @param id the ID of the Aids to Navigation to be deleted
     * @return the ResponseEntity with status 200 (OK)
     */
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @DeleteMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> deleteAidsToNavigation(@PathVariable BigInteger id) {
        log.debug("REST request to delete Aids to Navigation : {}", id);

        // Delete and retrieve the aids to navigation
        final AidsToNavigation aidsToNavigation = this.aidsToNavigationService.delete(id);

        // Now we should update all datasets that are affected in this area
        Optional.ofNullable(aidsToNavigation.getGeometry())
                .map(g -> this.datasetService.findAll(null, g, null, null, Boolean.FALSE, Pageable.unpaged()))
                .orElse(Page.empty())
                .stream()
                .forEach(this.datasetService::save);

        // And return the response
        return ResponseEntity.ok()
                .headers(HeaderUtil.createEntityDeletionAlert("aton", aidsToNavigation.getId().toString()))
                .build();
    }

    /**
     * DELETE /api/atons?ids=1,2,3 : Delete multiple Aids to Navigation.
     * <p/>
     * All entries are deleted in a single transaction and each of the affected
     * datasets is only updated once, after all the deletions are done.
     *
     * @param ids the IDs of the Aids to Navigation to be deleted
     * @return the ResponseEntity with status 200 (OK)
     */
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @DeleteMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> deleteMultipleAidsToNavigation(@RequestParam("ids") List<BigInteger> ids) {
        log.debug("REST request to delete multiple Aids to Navigation : {}", ids);

        // Delete and retrieve the aids to navigation
        final List<AidsToNavigation> deleted = this.aidsToNavigationService.deleteAll(ids);

        // Now pick up all datasets that are affected, only once each
        final Map<UUID, S201Dataset> affectedDatasets = new LinkedHashMap<>();
        deleted.stream()
                .map(AidsToNavigation::getGeometry)
                .filter(Objects::nonNull)
                .map(g -> this.datasetService.findAll(null, g, null, null, Boolean.FALSE, Pageable.unpaged()))
                .flatMap(Page::stream)
                .forEach(dataset -> affectedDatasets.putIfAbsent(dataset.getUuid(), dataset));

        // And update them
        affectedDatasets.values().forEach(this.datasetService::save);

        // And return the response
        return ResponseEntity.ok()
                .headers(HeaderUtil.createEntityDeletionAlert("aton", deleted.stream()
                        .map(AidsToNavigation::getId)
                        .map(BigInteger::toString)
                        .collect(Collectors.joining(","))))
                .build();
    }

    /**
     * Translates an Aid to Navigation into its slim chart representation. This
     * is done by hand, rather than through the object mapper, so that the
     * expensive generation of the S-201 content of the feature is skipped.
     *
     * @param aidsToNavigation the Aids to Navigation to be translated
     * @return the matching chart entry
     */
    protected AidsToNavigationMapEntryDto toMapEntry(AidsToNavigation aidsToNavigation) {
        final AidsToNavigationMapEntryDto entry = new AidsToNavigationMapEntryDto();
        entry.setId(aidsToNavigation.getId());
        entry.setIdCode(aidsToNavigation.getIdCode());
        entry.setAtonType(S201AtonTypes.fromLocalClass(aidsToNavigation.getClass()).getDescription());
        entry.setDateStart(aidsToNavigation.getDateStart());
        entry.setDateEnd(aidsToNavigation.getDateEnd());
        entry.setGeometry(aidsToNavigation.getGeometry());
        entry.setFeatureNames(Optional.ofNullable(aidsToNavigation.getFeatureNames())
                .orElse(Collections.emptySet())
                .stream()
                .map(this::toFeatureNameDto)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        return entry;
    }

    /**
     * Translates an Aids to Navigation feature name into its DTO counterpart.
     *
     * @param featureName the feature name to be translated
     * @return the matching feature name DTO
     */
    protected FeatureNameDto toFeatureNameDto(FeatureName featureName) {
        final FeatureNameDto dto = new FeatureNameDto();
        dto.setName(featureName.getName());
        dto.setLanguage(featureName.getLanguage());
        dto.setDisplayName(featureName.getDisplayName());
        return dto;
    }

}
