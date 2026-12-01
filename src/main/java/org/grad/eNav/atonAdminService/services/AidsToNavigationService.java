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

package org.grad.eNav.atonAdminService.services;

import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.grad.eNav.atonAdminService.exceptions.DataNotFoundException;
import org.grad.eNav.atonAdminService.models.domain.s201.*;
import org.grad.eNav.atonAdminService.models.dtos.datatables.DtPagingRequest;
import org.grad.eNav.atonAdminService.models.dtos.datatables.DtSortField;
import org.grad.eNav.atonAdminService.repos.AidsToNavigationRepo;
import org.grad.eNav.atonAdminService.utils.GeometryUtils;
import org.grad.eNav.atonAdminService.utils.SearchSortUtils;
import org.hibernate.search.backend.elasticsearch.ElasticsearchExtension;
import org.hibernate.search.engine.search.query.SearchFetchable;
import org.hibernate.search.engine.search.query.SearchQuery;
import org.hibernate.search.mapper.orm.Search;
import org.hibernate.search.mapper.orm.scope.SearchScope;
import org.hibernate.search.mapper.orm.session.SearchSession;
import org.locationtech.jts.geom.Geometry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * The Aids to Navigation Service.
 *
 * Service Implementation for managing the S-201 Aids to Navigation objects.
 *
 * @author Nikolaos Vastardis (email: Nikolaos.Vastardis@gla-rad.org)
 */
@Service
@Slf4j
public class AidsToNavigationService {

    /**
     * The Entity Manager.
     */
    @Autowired
    EntityManager entityManager;

    /**
     * The Aggregation Service.
     */
    @Autowired
    AggregationService aggregationService;

    /**
     * The Association Service.
     */
    @Autowired
    AssociationService associationService;

    /**
     * The Generic Aids to Navigation Repo.
     */
    @Autowired
    AidsToNavigationRepo aidsToNavigationRepo;

    // Service Variables
    private final String[] searchFields = new String[] {
            "idCode"
    };

    /**
     * Get all the Aids to Navigation in a pageable search.
     *
     * @param idCode the Aids to Navigation ID Code
     * @param geometry the geometry to match the Aids to Navigation for
     * @param fromTime the time to match the Aids to Navigation from
     * @param toTime the time to match the Aids to Navigation to
     * @param pageable the pagination information
     * @return the list of Aids to Navigation
     */
    @Transactional(readOnly = true)
    public Page<AidsToNavigation> findAll(String idCode,
                                          Geometry geometry,
                                          LocalDateTime fromTime,
                                          LocalDateTime toTime,
                                          Pageable pageable) {
        log.debug("Request to get Aids to Navigation in a pageable search");
        // Create the search query - always sort by name
        SearchQuery searchQuery = this.getAidsToNavigationSearchQuery(
                idCode,
                geometry,
                fromTime,
                toTime,
                Collections.singletonList(new DtSortField("id", true))
        );

        // Map the results to a paged response
        return Optional.of(searchQuery)
                .map(query -> pageable.isPaged() ? query.fetch(pageable.getPageNumber() * pageable.getPageSize(), pageable.getPageSize()) : query.fetchAll())
                .map(searchResult -> new PageImpl<AidsToNavigation>(searchResult.hits(), pageable, searchResult.total().hitCount()))
                .orElseGet(() -> new PageImpl<>(Collections.emptyList(), pageable, 0));
    }

    /**
     * Get the number of all the Aids to Navigation in the pageable search.
     *
     * @param idCode the Aids to Navigation ID Code
     * @param geometry the geometry to match the Aids to Navigation for
     * @param fromTime the time to match the Aids to Navigation from
     * @param toTime the time to match the Aids to Navigation to
     * @return the number of all matching Aids to Navigation
     */
    @Transactional(readOnly = true)
    public long findAllTotalCount(String idCode,
                                 Geometry geometry,
                                 LocalDateTime fromTime,
                                 LocalDateTime toTime) {
        log.debug("Request to get the total count of Aids to Navigation matching the pageable search");
        // Create the search query - always sort by name
        SearchQuery searchQuery = this.getAidsToNavigationSearchQuery(
                idCode,
                geometry,
                fromTime,
                toTime,
                Collections.singletonList(new DtSortField("id", true))
        );

        // Map the results to a paged response
        return Optional.of(searchQuery)
                .map(SearchFetchable::fetchTotalHitCount)
                .orElse(0L);
    }

    /**
     * Handles a datatables pagination request and returns the results list in
     * an appropriate format to be viewed by a datatables jQuery table.
     *
     * @param dtPagingRequest the Datatables pagination request
     * @return the Datatables paged response
     */
    @Transactional(readOnly = true)
    public Page<AidsToNavigation> handleDatatablesPagingRequest(DtPagingRequest dtPagingRequest) {
        log.debug("Request to get Aids to Navigation in a Datatables pageable search");
        // Create the search query
        SearchQuery searchQuery = this.getSearchAidsToNavigationQueryByText(
                dtPagingRequest.getSearch().getValue(),
                dtPagingRequest.getSearchSortFields()
        );

        // Map the results to a paged response
        return Optional.of(searchQuery)
                .map(query -> query.fetch(dtPagingRequest.getStart(), dtPagingRequest.getLength()))
                .map(searchResult -> new PageImpl<AidsToNavigation>(searchResult.hits(), dtPagingRequest.toPageRequest(), searchResult.total().hitCount()))
                .orElseGet(() -> new PageImpl<>(Collections.emptyList(), dtPagingRequest.toPageRequest(), 0));
    }

    /**
     * Returns the Aids to Navigation with the provided ID.
     *
     * @param id the ID of the Aids to Navigation
     * @return the matching Aids to Navigation
     * @throws DataNotFoundException if no Aids to Navigation carries that ID
     */
    @Transactional(readOnly = true)
    public AidsToNavigation findOne(BigInteger id) {
        log.debug("Request to get Aids to Navigation with ID : {}", id);
        return this.aidsToNavigationRepo.findById(id)
                .orElseThrow(() -> new DataNotFoundException(String.format("No Aid to Navigation found for the provided ID: %d", id)));
    }

    /**
     * Returns the Aids to Navigation based on the provided ID Code is that
     * exists.
     *
     * @param idCode the ID Code
     * @return the Aids to Navigation if that exists
     */
    public Optional<AidsToNavigation> findByIdCode(String idCode) {
        return this.aidsToNavigationRepo.findByIdCode(idCode);
    }

    /**
     * A simple saving operation that persists the models in the database using
     * the correct repository based on the instance type.
     *
     * @param aidsToNavigation the Aids to Navigation entity to be saved
     * @return the saved Aids to Navigation entity
     */
    @Transactional
    public AidsToNavigation save(AidsToNavigation aidsToNavigation) {
        log.debug("Request to save Aid to Navigation : {}", aidsToNavigation);

        // Update the entity ID if the Code ID was found
        this.aidsToNavigationRepo.findByIdCode(aidsToNavigation.getIdCode())
                .ifPresent(aton -> {
                    // Re-use the object ID
                    aidsToNavigation.setId(aton.getId());
                    // Re-use the existing information IDs
                    final AtomicInteger informationCounter = new AtomicInteger();
                    final List<BigInteger> informationIds = aton.getInformations()
                            .stream().map(Information::getId)
                            .toList();
                    aidsToNavigation.getInformations()
                            .stream()
                            .filter(inf -> informationCounter.get() < informationIds.size())
                            .forEach(inf -> inf.setId(informationIds.get(informationCounter.getAndIncrement())));

                    // For structures, we also need to delete all removed child equipment entries
                    if(aton instanceof StructureObject structure) {
                        // Re-use the existing fixing method IDs
                        final AtomicInteger fixingMethodCounter = new AtomicInteger();
                        final List<BigInteger> fixingMethodIds = structure.getFixingMethods()
                                .stream().map(Information::getId)
                                .toList();
                        ((StructureObject)aidsToNavigation).getFixingMethods()
                                .stream()
                                .filter(fm -> fixingMethodCounter.get() < fixingMethodIds.size())
                                .forEach(fm -> fm.setId(fixingMethodIds.get(fixingMethodCounter.getAndIncrement())));

                        // Re-use the existing positioning method IDs
                        final AtomicInteger positioningMethodCounter = new AtomicInteger();
                        final List<BigInteger> positioningMethodIds = structure.getPositioningMethods()
                                .stream().map(Information::getId)
                                .toList();
                        ((StructureObject)aidsToNavigation).getPositioningMethods()
                                .stream()
                                .filter(pm -> positioningMethodCounter.get() < positioningMethodIds.size())
                                .forEach(pm -> pm.setId(positioningMethodIds.get(positioningMethodCounter.getAndIncrement())));

                        // Get all the equipment of the updated entry
                        final Set<String> equipmentIdsCodes = ((StructureObject)aidsToNavigation).getChildren()
                                .stream()
                                .map(Equipment::getIdCode)
                                .collect(Collectors.toSet());
                        // Now find all equipment from the old entry that are not included and delete them
                        structure.getChildren()
                                .stream()
                                .filter(equipment -> !equipmentIdsCodes.contains(equipment.getIdCode()))
                                .map(Equipment::getId)
                                .forEach(this::delete);
                    }

                    // For generic buoys, we also need to delete all removed connected entries
                    if(aton instanceof GenericBuoy buoy) {
                        // Get all the topmark parts of the updated entry
                        final Set<String> topmarkIdsCodes = ((GenericBuoy)aidsToNavigation).getTopmarkParts()
                                .stream()
                                .map(Topmark::getIdCode)
                                .collect(Collectors.toSet());
                        // Now find all topmark parts from the old entry that are not included and delete them
                        buoy.getTopmarkParts()
                                .stream()
                                .filter(topmark -> !topmarkIdsCodes.contains(topmark.getIdCode()))
                                .map(Topmark::getId)
                                .forEach(this::delete);

                        // Delete the previously connected shackle if it is no longer connected
                        final String shackleIdCode = Optional.ofNullable(((GenericBuoy)aidsToNavigation).getShackleToBuoyConnected())
                                .map(MooringShackle::getIdCode)
                                .orElse(null);
                        Optional.ofNullable(buoy.getShackleToBuoyConnected())
                                .filter(shackle -> !Objects.equals(shackle.getIdCode(), shackleIdCode))
                                .map(MooringShackle::getId)
                                .ifPresent(this::delete);

                        // Delete the previously hanging bridle if it is no longer connected
                        final String bridleIdCode = Optional.ofNullable(((GenericBuoy)aidsToNavigation).getBuoyHangs())
                                .map(Bridle::getIdCode)
                                .orElse(null);
                        Optional.ofNullable(buoy.getBuoyHangs())
                                .filter(bridle -> !Objects.equals(bridle.getIdCode(), bridleIdCode))
                                .map(Bridle::getId)
                                .ifPresent(this::delete);

                        // Delete the previously attached counter weight if it is no longer connected
                        final String counterWeightIdCode = Optional.ofNullable(((GenericBuoy)aidsToNavigation).getBuoyAttached())
                                .map(CounterWeight::getIdCode)
                                .orElse(null);
                        Optional.ofNullable(buoy.getBuoyAttached())
                                .filter(counterWeight -> !Objects.equals(counterWeight.getIdCode(), counterWeightIdCode))
                                .map(CounterWeight::getId)
                                .ifPresent(this::delete);
                    }

                    // Re-sure the object ID for sectored light characteristics
                    if(aton instanceof LightSectored light) {
                        // Re-use the existing sector characteristic IDs
                        final AtomicInteger sectorCharacteristicCounter = new AtomicInteger();
                        final List<BigInteger> sectorCharacteristicIds = light.getSectorCharacteristics()
                                .stream().map(SectorCharacteristics::getId)
                                .toList();
                        ((LightSectored)aidsToNavigation).getSectorCharacteristics()
                                .stream()
                                .filter(sc -> sectorCharacteristicCounter.get() < sectorCharacteristicIds.size())
                                .forEach(sc -> sc.setId(sectorCharacteristicIds.get(sectorCharacteristicCounter.getAndIncrement())));
                    }

                    // For mooring shackles, we also need to delete all removed connected entries
                    if(aton instanceof MooringShackle shackle) {
                        // Delete the previously connected anchor if it is no longer connected
                        final String anchorIdCode = Optional.ofNullable(((MooringShackle)aidsToNavigation).getShackleToAnchorConnectedTo())
                                .map(SinkerAnchor::getIdCode)
                                .orElse(null);
                        Optional.ofNullable(shackle.getShackleToAnchorConnectedTo())
                                .filter(anchor -> !Objects.equals(anchor.getIdCode(), anchorIdCode))
                                .map(SinkerAnchor::getId)
                                .ifPresent(this::delete);

                        // Get all the connected swivels of the updated entry
                        final Set<String> swivelIdsCodes = ((MooringShackle)aidsToNavigation).getShackleToSwivelConnectedTo()
                                .stream()
                                .map(Swivel::getIdCode)
                                .collect(Collectors.toSet());
                        // Now find all connected swivels from the old entry that are not included and delete them
                        shackle.getShackleToSwivelConnectedTo()
                                .stream()
                                .filter(swivel -> !swivelIdsCodes.contains(swivel.getIdCode()))
                                .map(Swivel::getId)
                                .forEach(this::delete);

                        // Get all the connected cables of the updated entry
                        final Set<String> cableIdsCodes = ((MooringShackle)aidsToNavigation).getShackleToCableConnectedTo()
                                .stream()
                                .map(CableSubmarine::getIdCode)
                                .collect(Collectors.toSet());
                        // Now find all connected cables from the old entry that are not included and delete them
                        shackle.getShackleToCableConnectedTo()
                                .stream()
                                .filter(cable -> !cableIdsCodes.contains(cable.getIdCode()))
                                .map(CableSubmarine::getId)
                                .forEach(this::delete);
                    }

                    // For bridles, we also need to delete all removed connected entries
                    if(aton instanceof Bridle bridle) {
                        // Delete the previously hanging swivel if it is no longer connected
                        final String swivelIdCode = Optional.ofNullable(((Bridle)aidsToNavigation).getBridleHangs())
                                .map(Swivel::getIdCode)
                                .orElse(null);
                        Optional.ofNullable(bridle.getBridleHangs())
                                .filter(swivel -> !Objects.equals(swivel.getIdCode(), swivelIdCode))
                                .map(Swivel::getId)
                                .ifPresent(this::delete);

                        // Get all the attached cables of the updated entry
                        final Set<String> cableIdsCodes = ((Bridle)aidsToNavigation).getBridleAttacheds()
                                .stream()
                                .map(CableSubmarine::getIdCode)
                                .collect(Collectors.toSet());
                        // Now find all attached cables from the old entry that are not included and delete them
                        bridle.getBridleAttacheds()
                                .stream()
                                .filter(cable -> !cableIdsCodes.contains(cable.getIdCode()))
                                .map(CableSubmarine::getId)
                                .forEach(this::delete);
                    }
                });

        // Now save for each type
        final AidsToNavigation saved = this.aidsToNavigationRepo.save(aidsToNavigation);

        // Update the associations and aggregations links
        saved.setPeerAtonAggregations(this.aggregationService.updateAidsToNavigationAggregations(saved.getIdCode(), aidsToNavigation.getPeerAtonAggregations()));
        saved.setPeerAtonAssociations(this.associationService.updateAidsToNavigationAssociations(saved.getIdCode(), aidsToNavigation.getPeerAtonAssociations()));

        // DO NOT REMOVE: Perform a log, which also handles lazy loading!
        log.debug(String.format("Saved Aid to Navigation %s with %d aggregations and %d associations.",
                saved.getIdCode(),
                saved.getPeerAtonAggregations().size(),
                saved.getPeerAtonAssociations().size()));

        // Return the saved entry
        return saved;
    }

    /**
     * Delete the Aids to Navigation by ID.
     *
     * @param id the ID of the Aids to Navigation
     */
    @Transactional
    public AidsToNavigation delete(BigInteger id) {
        log.debug("Request to delete Aids to Navigation with ID : {}", id);

        // Make sure the station node exists
        final AidsToNavigation aidsToNavigation = this.aidsToNavigationRepo.findById(id)
                .orElseThrow(() -> new DataNotFoundException(String.format("No Aid to Navigation found for the provided ID: %d", id)));

        // Update the associations and aggregations links and clean up
        this.removePeerLinks(aidsToNavigation);

        // Now delete the aid to navigation
        this.aidsToNavigationRepo.delete(aidsToNavigation);

        // And return the object for AOP
        return aidsToNavigation;
    }

    /**
     * Delete multiple Aids to Navigation by their IDs, as a single operation.
     * Either all the requested entries get deleted, or none of them.
     *
     * @param ids the IDs of the Aids to Navigation
     * @return the deleted Aids to Navigation
     */
    @Transactional
    public List<AidsToNavigation> deleteAll(Collection<BigInteger> ids) {
        log.debug("Request to delete Aids to Navigation with IDs : {}", ids);

        // Make sure all the entries exist before touching any of them
        final List<AidsToNavigation> aidsToNavigation = new LinkedHashSet<>(ids).stream()
                .map(id -> this.aidsToNavigationRepo.findById(id)
                        .orElseThrow(() -> new DataNotFoundException(String.format("No Aid to Navigation found for the provided ID: %d", id))))
                .toList();

        // Clean up the links of all entries first, since some might be removed
        // through the cascading deletion of others
        aidsToNavigation.forEach(this::removePeerLinks);

        // Now delete the entries, unless a cascade has already removed them
        // (e.g. the equipment of a structure that is also being deleted)
        aidsToNavigation.stream()
                .filter(this.entityManager::contains)
                .forEach(this.aidsToNavigationRepo::delete);

        // And return the deleted objects
        return aidsToNavigation;
    }

    /**
     * Removes an Aid to Navigation from all the aggregations and associations
     * it participates in, and deletes the ones that end up empty.
     *
     * @param aidsToNavigation the Aid to Navigation to be unlinked
     */
    private void removePeerLinks(AidsToNavigation aidsToNavigation) {
        aidsToNavigation.getPeerAtonAggregations().stream()
                .peek(aggr -> aggr.getAtonAggregationBies().remove(aidsToNavigation))
                .filter(aggr -> aggr.getAtonAggregationBies().isEmpty())
                .map(AtonAggregation::getId)
                .forEach(this.aggregationService::delete);
        aidsToNavigation.getPeerAtonAssociations().stream()
                .peek(asso -> asso.getAtonAssociationBies().remove(aidsToNavigation))
                .filter(asso -> asso.getAtonAssociationBies().isEmpty())
                .map(AtonAssociation::getId)
                .forEach(this.associationService::delete);
    }

    /**
     * Delete the Aids to Navigation by its AtoN number.
     *
     * @param idCode the ID Code of the Aids to Navigation
     */
    @Transactional
    public AidsToNavigation deleteByIdCode(String idCode) throws DataNotFoundException {
        log.debug("Request to delete Aid to Navigation with AtoN number : {}", idCode);
        BigInteger id = this.aidsToNavigationRepo.findByIdCode(idCode)
                .map(AidsToNavigation::getId)
                .orElseThrow(() ->
                        new DataNotFoundException(String.format("No Aid to Navigation found for the provided AtoN ID Code: %s", idCode))
                );
        return this.delete(id);
    }

    /**
     * Constructs a hibernate search query using Lucene based on the provided
     * search test. This query will be based solely on the station nodes table
     * and will include the following fields:
     * - UID
     * - Type
     * - Message
     *
     * @param searchText the text to be searched
     * @param sortFields the sorting selection for the search query
     * @return the full text query
     */
    protected SearchQuery<AidsToNavigation> getSearchAidsToNavigationQueryByText(String searchText, Collection<DtSortField> sortFields) {
        SearchSession searchSession = Search.session( this.entityManager );
        SearchScope<AidsToNavigation> scope = searchSession.scope( AidsToNavigation.class );
        return searchSession.search( scope )
                .where(f -> f.wildcard()
                        .fields( this.searchFields )
                        .matching( Optional.ofNullable(searchText).map(st -> "*"+st).orElse("") + "*" ))
                .sort(f -> SearchSortUtils.buildSort(f, sortFields))
                .toQuery();
    }

    /**
     * Constructs a hibernate search query using Lucene based on the provided
     * AtoN UID and geometry. This query will be based solely on the aton
     * messages table and will include the following fields:
     * - UID
     * - Geometry
     * For any more elaborate search, the getSearchMessageQueryByText funtion
     * can be used.
     *
     * @param idCode the AtoN ID Code to be searched
     * @param geometry the geometry that the results should intersect with
     * @param geometry the geometry that the results should intersect with
     * @param fromTime the date-time the results should match from
     * @param sortFields the sorting selection for the search query
     * @return the full text query
     */
    protected SearchQuery<AidsToNavigation> getAidsToNavigationSearchQuery(String idCode,
                                                                           Geometry geometry,
                                                                           LocalDateTime fromTime,
                                                                           LocalDateTime toTime,
                                                                           Collection<DtSortField> sortFields) {
        // Then build and return the hibernate-search query
        SearchSession searchSession = Search.session( this.entityManager );
        SearchScope<AidsToNavigation> scope = searchSession.scope( AidsToNavigation.class );
        return searchSession.search( scope )
                .where( f -> f.bool(b -> {
                            b.must(f.matchAll());
                            Optional.ofNullable(idCode).ifPresent(v -> b.must(f.match()
                                    .field("idCode")
                                    .matching(v)));
                            Optional.ofNullable(geometry).ifPresent(g-> b.must(f.extension(ElasticsearchExtension.get())
                                    .fromJson(GeometryUtils.geoShapeIntersectsQuery("geometry", g))));
                            Optional.ofNullable(fromTime).ifPresent(v -> b.must(f.range()
                                    .field("dateEnd")
                                    .atLeast(fromTime.toLocalDate())));
                            Optional.ofNullable(toTime).map(LocalDateTime::toLocalDate).ifPresent(v -> b.must(f.range()
                                    .field("dateStart")
                                    .atMost(toTime.toLocalDate())));
                        })
                )
                .sort(f -> SearchSortUtils.buildSort(f, sortFields))
                .toQuery();
    }

}
