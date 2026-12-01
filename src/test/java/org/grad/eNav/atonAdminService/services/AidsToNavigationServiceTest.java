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

import _int.iho.s_201.gml.cs0._2.ChangeTypesType;
import _int.iho.s_201.gml.cs0._2.LightCharacteristicType;
import jakarta.persistence.EntityManager;
import org.grad.eNav.atonAdminService.exceptions.DataNotFoundException;
import org.grad.eNav.atonAdminService.models.domain.s201.*;
import org.grad.eNav.atonAdminService.models.dtos.datatables.*;
import org.grad.eNav.atonAdminService.repos.AidsToNavigationRepo;
import org.hibernate.search.engine.search.query.SearchQuery;
import org.hibernate.search.engine.search.query.SearchResult;
import org.hibernate.search.engine.search.query.SearchResultTotal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AidsToNavigationServiceTest {

    /**
     * The Tested Service.
     */
    @InjectMocks
    @Spy
    AidsToNavigationService aidsToNavigationService;

    /**
     * The Aggregation Service mock.
     */
    @Mock
    AggregationService aggregationService;

    /**
     * The Association Service mock.
     */
    @Mock
    AssociationService associationService;

    /**
     * The Entity Manager mock.
     */
    @Mock
    EntityManager entityManager;

    /**
     * The Aids to Navigation Repo mock.
     */
    @Mock
    AidsToNavigationRepo aidsToNavigationRepo;

    // Test Variables
    private List<AidsToNavigation> aidsToNavigationList;
    private Pageable pageable;
    private AidsToNavigation newAidsToNavigation;
    private AidsToNavigation existingAidsToNavigation;

    /**
     * Common setup for all the tests.
     */
    @BeforeEach
    void setup() {
        // Create a temp geometry factory to get a test geometries
        GeometryFactory factory = new GeometryFactory(new PrecisionModel(), 4326);

        // Initialise the AtoN messages list
        this.aidsToNavigationList = new ArrayList<>();
        for(long i=0; i<10; i++) {
            AidsToNavigation aidsToNavigation = new BeaconCardinal();
            aidsToNavigation.setId(BigInteger.valueOf(i));
            aidsToNavigation.setIdCode("ID"+i);
            aidsToNavigation.setGeometry(factory.createPoint(new Coordinate(i%180, i%90)));
            // Add the feature name entries
            FeatureName featureName = new FeatureName();
            featureName.setName("Aton No" + i);
            aidsToNavigation.setFeatureNames(Collections.singleton(featureName));
            // Add the information entries
            AtonStatusInformation information = new AtonStatusInformation();
            information.setText("Description of AtoN No" + i);
            information.setChangeTypes(ChangeTypesType.TEMPORARY_CHANGES);
            aidsToNavigation.setInformations(Collections.singleton(information));
            this.aidsToNavigationList.add(aidsToNavigation);
        }

        // Create a pageable definition
        this.pageable = PageRequest.of(0, 5);

        // Create a new AtoN message
        this.newAidsToNavigation = new BeaconCardinal();
        this.newAidsToNavigation.setIdCode("ID001");
        this.newAidsToNavigation.setGeometry(factory.createPoint(new Coordinate(1, 1)));
        // Add the feature name entries
        FeatureName newFeatureName = new FeatureName();
        newFeatureName.setName("Aton No 1");
        newAidsToNavigation.setFeatureNames(Collections.singleton(newFeatureName));
        // Add the information entries
        AtonStatusInformation newInformation = new AtonStatusInformation();
        newInformation.setText("Description of AtoN No 1");
        newInformation.setChangeTypes(ChangeTypesType.TEMPORARY_CHANGES);
        newAidsToNavigation.setInformations(Collections.singleton(newInformation));

        // Create an existing AtoN message with ID
        this.existingAidsToNavigation = new BeaconCardinal();
        this.existingAidsToNavigation.setId(BigInteger.valueOf(1));
        this.existingAidsToNavigation.setIdCode("ID010");
        this.existingAidsToNavigation.setGeometry(factory.createPoint(new Coordinate(10, 10)));
        // Add the feature name entries
        FeatureName existingFeatureName = new FeatureName();
        existingFeatureName.setName("Aton No 10");
        existingAidsToNavigation.setFeatureNames(Collections.singleton(existingFeatureName));
        // Add the information entries
        AtonStatusInformation existingInformation = new AtonStatusInformation();
        existingInformation.setText("Description of AtoN No 10");
        existingInformation.setChangeTypes(ChangeTypesType.TEMPORARY_CHANGES);
        existingAidsToNavigation.setInformations(Collections.singleton(existingInformation));
    }

    /**
     * Test that we can search for all the Aids to Navigation currently present
     * in the database and matching the provided criteria, through a paged call.
     */
    @Test
    void testFindAllPaged() {
        // Mock the full text query
        SearchQuery<AidsToNavigation> mockedQuery = mock(SearchQuery.class);
        SearchResult<AidsToNavigation> searchResult = mock(SearchResult.class);
        SearchResultTotal searchResultTotal = mock(SearchResultTotal.class);
        doReturn(searchResult).when(mockedQuery).fetch(any(), any());
        doReturn(this.aidsToNavigationList.subList(0, 5)).when(searchResult).hits();
        doReturn(searchResultTotal).when(searchResult).total();
        doReturn(10L).when(searchResultTotal).hitCount();
        doReturn(mockedQuery).when(this.aidsToNavigationService).getAidsToNavigationSearchQuery(any(), any(), any(), any(), any());

        // Perform the service call
        Page<AidsToNavigation> result = this.aidsToNavigationService.findAll("uid", null, null, null, pageable);

        // Test the result
        assertNotNull(result);
        assertEquals(5, result.getSize());

        // Test each of the result entries
        for(int i=0; i < result.getSize(); i++){
            assertEquals(this.aidsToNavigationList.get(i).getId(), result.getContent().get(i).getId());
            assertEquals(this.aidsToNavigationList.get(i).getIdCode(), result.getContent().get(i).getIdCode());
            assertEquals(this.aidsToNavigationList.get(i).getInformations().size(), result.getContent().get(i).getInformations().size());
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getFileLocator).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getFileLocator).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getFileReference).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getFileReference).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getHeadline).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getHeadline).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getLanguage).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getLanguage).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getText).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getText).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getFeatureNames().size(), result.getContent().get(i).getFeatureNames().size());
            assertEquals(this.aidsToNavigationList.get(i).getFeatureNames().stream().findFirst().map(FeatureName::getName).orElse(null),
                    result.getContent().get(i).getFeatureNames().stream().findFirst().map(FeatureName::getName).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getFeatureNames().stream().findFirst().map(FeatureName::getDisplayName).orElse(null),
                    result.getContent().get(i).getFeatureNames().stream().findFirst().map(FeatureName::getDisplayName).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getFeatureNames().stream().findFirst().map(FeatureName::getLanguage).orElse(null),
                    result.getContent().get(i).getFeatureNames().stream().findFirst().map(FeatureName::getLanguage).orElse(null));
        }
    }

    /**
     * Test that we can easily access the total number of results included in
     * the search for all the Aids to Navigation currently present
     * in the database and matching the provided criteria.
     */
    @Test
    void testFindAllTotalCount() {
        // Mock the full text query
        SearchQuery<AidsToNavigation> mockedQuery = mock(SearchQuery.class);
        doReturn(10L).when(mockedQuery).fetchTotalHitCount();
        doReturn(mockedQuery).when(this.aidsToNavigationService).getAidsToNavigationSearchQuery(any(), any(), any(), any(), any());

        // Perform the service call
        long result = this.aidsToNavigationService.findAllTotalCount("uid", null, null, null);

        // Test the result
        assertEquals(10, result);
    }

    /**
     * Test that we can retrieve the paged list of station nodes for a
     * Datatables pagination request (which by the way also includes search and
     * sorting definitions).
     */
    @Test
    void testGetStationNodesForDatatables() {
        // First create the pagination request
        DtPagingRequest dtPagingRequest = new DtPagingRequest();
        dtPagingRequest.setStart(0);
        dtPagingRequest.setLength(5);

        // Set the pagination request columns
        dtPagingRequest.setColumns(new ArrayList());
        Stream.of("uid", "type", "message")
                .map(DtColumn::new)
                .forEach(dtPagingRequest.getColumns()::add);

        // Set the pagination request ordering
        DtOrder dtOrder = new DtOrder();
        dtOrder.setColumn(0);
        dtOrder.setDir(DtDirection.asc);
        dtPagingRequest.setOrder(Collections.singletonList(dtOrder));

        // Set the pagination search
        DtSearch dtSearch = new DtSearch();
        dtSearch.setValue("search-term");
        dtPagingRequest.setSearch(dtSearch);

        // Mock the full text query
        SearchQuery mockedQuery = mock(SearchQuery.class);
        SearchResult mockedResult = mock(SearchResult.class);
        SearchResultTotal mockedResultTotal = mock(SearchResultTotal.class);
        doReturn(5L).when(mockedResultTotal).hitCount();
        doReturn(mockedResultTotal).when(mockedResult).total();
        doReturn(this.aidsToNavigationList.subList(0, 5)).when(mockedResult).hits();
        doReturn(mockedResult).when(mockedQuery).fetch(any(), any());
        doReturn(mockedQuery).when(this.aidsToNavigationService).getSearchAidsToNavigationQueryByText(any(), any());

        // Perform the service call
        Page<AidsToNavigation> result = this.aidsToNavigationService.handleDatatablesPagingRequest(dtPagingRequest);

        // Validate the result
        assertNotNull(result);
        assertEquals(5, result.getSize());

        // Test each of the result entries
        for(int i=0; i < result.getSize(); i++){
            assertEquals(this.aidsToNavigationList.get(i).getId(), result.getContent().get(i).getId());
            assertEquals(this.aidsToNavigationList.get(i).getIdCode(), result.getContent().get(i).getIdCode());
            assertEquals(this.aidsToNavigationList.get(i).getInformations().size(), result.getContent().get(i).getInformations().size());
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getFileLocator).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getFileLocator).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getFileReference).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getFileReference).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getHeadline).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getHeadline).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getLanguage).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getLanguage).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getInformations().stream().findFirst().map(Information::getText).orElse(null),
                    result.getContent().get(i).getInformations().stream().findFirst().map(Information::getText).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getFeatureNames().size(), result.getContent().get(i).getFeatureNames().size());
            assertEquals(this.aidsToNavigationList.get(i).getFeatureNames().stream().findFirst().map(FeatureName::getName).orElse(null),
                    result.getContent().get(i).getFeatureNames().stream().findFirst().map(FeatureName::getName).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getFeatureNames().stream().findFirst().map(FeatureName::getDisplayName).orElse(null),
                    result.getContent().get(i).getFeatureNames().stream().findFirst().map(FeatureName::getDisplayName).orElse(null));
            assertEquals(this.aidsToNavigationList.get(i).getFeatureNames().stream().findFirst().map(FeatureName::getLanguage).orElse(null),
                    result.getContent().get(i).getFeatureNames().stream().findFirst().map(FeatureName::getLanguage).orElse(null));
        }
    }

    /**
     * Test that we can save correctly a new or existing Aids to Navigation
     * entry if all the validation checks are successful.
     */
    @Test
    void testSave() {
        doReturn(this.newAidsToNavigation).when(this.aidsToNavigationRepo).save(any());

        // Perform the service call
        AidsToNavigation result = this.aidsToNavigationService.save(this.newAidsToNavigation);

        // Test the result
        assertNotNull(result);
        assertEquals(this.newAidsToNavigation.getId(), result.getId());
        assertEquals(this.newAidsToNavigation.getIdCode(), result.getIdCode());
        assertEquals(this.newAidsToNavigation.getInformations().size(), result.getInformations().size());
        assertEquals(this.newAidsToNavigation.getInformations().stream().findFirst().map(Information::getFileLocator).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getFileLocator).orElse(null));
        assertEquals(newAidsToNavigation.getInformations().stream().findFirst().map(Information::getFileReference).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getFileReference).orElse(null));
        assertEquals(newAidsToNavigation.getInformations().stream().findFirst().map(Information::getHeadline).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getHeadline).orElse(null));
        assertEquals(newAidsToNavigation.getInformations().stream().findFirst().map(Information::getLanguage).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getLanguage).orElse(null));
        assertEquals(newAidsToNavigation.getInformations().stream().findFirst().map(Information::getText).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getText).orElse(null));
        assertEquals(newAidsToNavigation.getFeatureNames().size(), result.getFeatureNames().size());
        assertEquals(newAidsToNavigation.getFeatureNames().stream().findFirst().map(FeatureName::getName).orElse(null),
                result.getFeatureNames().stream().findFirst().map(FeatureName::getName).orElse(null));
        assertEquals(newAidsToNavigation.getFeatureNames().stream().findFirst().map(FeatureName::getDisplayName).orElse(null),
                result.getFeatureNames().stream().findFirst().map(FeatureName::getDisplayName).orElse(null));
        assertEquals(newAidsToNavigation.getFeatureNames().stream().findFirst().map(FeatureName::getLanguage).orElse(null),
                result.getFeatureNames().stream().findFirst().map(FeatureName::getLanguage).orElse(null));

        // Also, that a saving call took place in the repository
        verify(this.aidsToNavigationRepo, times(1)).save(this.newAidsToNavigation);
        verify(this.aggregationService, times(1)).updateAidsToNavigationAggregations(eq(this.newAidsToNavigation.getIdCode()), eq(Collections.emptySet()));
        verify(this.associationService, times(1)).updateAidsToNavigationAssociations(eq(this.newAidsToNavigation.getIdCode()), eq(Collections.emptySet()));
    }

    /**
     * Test that we can update correctly a new or existing Aids to Navigation
     * entry if all the validation checks are successful. In this case we also
     * need to remove old equipment entries that are not present in the updated
     * structure version.
     */
    @Test
    void testUpdateRemoveOldEquipment() {
        // In this scenario create an updated version of the existing aton without an ID
        AidsToNavigation updatedAton = this.newAidsToNavigation;
        updatedAton.setId(null);
        updatedAton.setIdCode(this.existingAidsToNavigation.getIdCode());
        updatedAton.setInformations(this.existingAidsToNavigation.getInformations());
        updatedAton.setFeatureNames(this.existingAidsToNavigation.getFeatureNames());

        // Now create the existing equipment (light to also have light characteristics)
        final LightSectored existingLightSectored = new LightSectored();
        existingLightSectored.setIdCode("ID1000");
        existingLightSectored.setId(BigInteger.valueOf(1000));
        // Now add it to the existing structure (cardinal beacon) - this will need to be removed
        ((BeaconCardinal)this.existingAidsToNavigation).setChildren(Collections.singleton(existingLightSectored));

        // Make sure we can retrieve and save the correct AtoN
        doReturn(Optional.of(this.existingAidsToNavigation)).when(this.aidsToNavigationRepo).findByIdCode(any());
        doAnswer(inv -> {
            AidsToNavigation aton = inv.getArgument(0);
            aton.setId(this.existingAidsToNavigation.getId());
            return aton;
        }).when(this.aidsToNavigationRepo).save(any());
        doReturn(existingLightSectored).when(this.aidsToNavigationService).delete(eq(existingLightSectored.getId()));

        // Perform the service call
        AidsToNavigation result = this.aidsToNavigationService.save(updatedAton);

        // Test the result
        assertNotNull(result);
        assertNotNull(result.getId());
        assertEquals(this.existingAidsToNavigation.getId(), result.getId());
        assertEquals(this.existingAidsToNavigation.getIdCode(), result.getIdCode());
        assertEquals(this.existingAidsToNavigation.getInformations().size(), result.getInformations().size());
        assertEquals(this.existingAidsToNavigation.getInformations().stream().findFirst().map(Information::getFileLocator).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getFileLocator).orElse(null));
        assertEquals(existingAidsToNavigation.getInformations().stream().findFirst().map(Information::getFileReference).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getFileReference).orElse(null));
        assertEquals(existingAidsToNavigation.getInformations().stream().findFirst().map(Information::getHeadline).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getHeadline).orElse(null));
        assertEquals(existingAidsToNavigation.getInformations().stream().findFirst().map(Information::getLanguage).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getLanguage).orElse(null));
        assertEquals(existingAidsToNavigation.getInformations().stream().findFirst().map(Information::getText).orElse(null),
                result.getInformations().stream().findFirst().map(Information::getText).orElse(null));
        assertEquals(existingAidsToNavigation.getFeatureNames().size(), result.getFeatureNames().size());
        assertEquals(existingAidsToNavigation.getFeatureNames().stream().findFirst().map(FeatureName::getName).orElse(null),
                result.getFeatureNames().stream().findFirst().map(FeatureName::getName).orElse(null));
        assertEquals(existingAidsToNavigation.getFeatureNames().stream().findFirst().map(FeatureName::getDisplayName).orElse(null),
                result.getFeatureNames().stream().findFirst().map(FeatureName::getDisplayName).orElse(null));
        assertEquals(existingAidsToNavigation.getFeatureNames().stream().findFirst().map(FeatureName::getLanguage).orElse(null),
                result.getFeatureNames().stream().findFirst().map(FeatureName::getLanguage).orElse(null));

        // Also, that a saving call took place in the repository
        verify(this.aidsToNavigationRepo, times(1)).save(updatedAton);
        verify(this.aggregationService, times(1)).updateAidsToNavigationAggregations(eq(this.existingAidsToNavigation.getIdCode()), eq(Collections.emptySet()));
        verify(this.associationService, times(1)).updateAidsToNavigationAssociations(eq(this.existingAidsToNavigation.getIdCode()), eq(Collections.emptySet()));

        // Test that the equipment IDs was removed
        verify(aidsToNavigationService, times(1)).delete(existingLightSectored.getId());
    }

    /**
     * Test that we can update correctly a new or existing Aids to Navigation
     * entry if all the validation checks are successful. In this case we also
     * need to update the sector characteristics for sectored lights.
     */
    @Test
    void testUpdateSectorInformation() {
        // Create an equipment (light to also have light characteristics)
        final LightSectored newLightSectored = new LightSectored();
        newLightSectored.setIdCode("ID1000");
        final SectorCharacteristics newSectorCharacteristics = new SectorCharacteristics();
        newSectorCharacteristics.setLightCharacteristic(LightCharacteristicType.VERY_QUICK_FLASHING);
        newLightSectored.setSectorCharacteristics(Collections.singleton(newSectorCharacteristics));
        // Now create the existing equipment (light to also have light characteristics)
        final LightSectored existingLightSectored = new LightSectored();
        existingLightSectored.setId(BigInteger.valueOf(1000));
        existingLightSectored.setIdCode("ID1000");
        final SectorCharacteristics existingSectorCharacteristics = new SectorCharacteristics();
        existingSectorCharacteristics.setId(BigInteger.valueOf(1001));
        existingSectorCharacteristics.setLightCharacteristic(LightCharacteristicType.LONG_FLASHING);
        existingLightSectored.setSectorCharacteristics(Collections.singleton(existingSectorCharacteristics));

        // Make sure we can retrieve and save the correct AtoN
        doReturn(Optional.of(existingLightSectored)).when(this.aidsToNavigationRepo).findByIdCode(any());
        doReturn(newLightSectored).when(this.aidsToNavigationRepo).save(any());

        // Perform the service call
        AidsToNavigation result = this.aidsToNavigationService.save(newLightSectored);

        // Test the result
        assertNotNull(result);
        assertNotNull(newLightSectored.getId());
        assertEquals(newLightSectored.getId(), result.getId());
        assertEquals(newLightSectored.getIdCode(), result.getIdCode());
        assertNotNull(((LightSectored)result).getSectorCharacteristics());
        assertEquals(1, ((LightSectored)result).getSectorCharacteristics().size());
        assertNotNull(((LightSectored)result).getSectorCharacteristics().stream()
                .findFirst().orElse(null));
        assertEquals(existingSectorCharacteristics.getId(), ((LightSectored)result).getSectorCharacteristics().stream()
                .findFirst().map(SectorCharacteristics::getId).orElse(null));

        // Also, that a saving call took place in the repository
        verify(this.aidsToNavigationRepo, times(1)).save(newLightSectored);
    }

    /**
     * Test that we can successfully delete an existing Aids to Navigation entry.
     */
    @Test
    void testDelete() throws DataNotFoundException {
        doReturn(Optional.of(this.existingAidsToNavigation)).when(this.aidsToNavigationRepo).findById(this.existingAidsToNavigation.getId());
        doNothing().when(this.aidsToNavigationRepo).delete(this.existingAidsToNavigation);

        // Perform the service call
        this.aidsToNavigationService.delete(this.existingAidsToNavigation.getId());

        // Verify that a deletion call took place in the repository
        verify(this.aidsToNavigationRepo, times(1)).delete(this.existingAidsToNavigation);
    }

    /**
     * Test that if we try to delete a non-existing Aids to Navigation entry
     * then a DataNotFoundException will be thrown.
     */
    @Test
    void testDeleteNotFound() {
        doReturn(Optional.empty()).when(this.aidsToNavigationRepo).findById(this.existingAidsToNavigation.getId());

        // Perform the service call
        assertThrows(DataNotFoundException.class, () ->
                this.aidsToNavigationService.delete(this.existingAidsToNavigation.getId())
        );
    }

    /**
     * Test that we can successfully delete an existing Aids to Navigation entry
     * by its AtoN Number.
     */
    @Test
    void testDeleteByIdCode() {
        doReturn(Optional.of(this.existingAidsToNavigation)).when(this.aidsToNavigationRepo).findByIdCode(this.existingAidsToNavigation.getIdCode());
        doReturn(this.existingAidsToNavigation).when(this.aidsToNavigationService).delete(this.existingAidsToNavigation.getId());

        // Perform the service call
        this.aidsToNavigationService.deleteByIdCode(this.existingAidsToNavigation.getIdCode());

        // Verify that a deletion call took place in the repository
        verify(this.aidsToNavigationService, times(1)).delete(this.existingAidsToNavigation.getId());
    }

    /**
     * Test that if we try to delete a non-existing Aids to Navigation entry by
     * its AtoN Number then a DataNotFoundException will be thrown.
     */
    @Test
    void testDeleteByAtonNumberNotFound() {
        doReturn(Optional.empty()).when(this.aidsToNavigationRepo).findByIdCode(this.existingAidsToNavigation.getIdCode());

        // Perform the service call
        assertThrows(DataNotFoundException.class, () ->
                this.aidsToNavigationService.deleteByIdCode(this.existingAidsToNavigation.getIdCode())
        );
    }

    /**
     * Test that we can delete multiple Aids to Navigation, where repeated IDs
     * and entries already removed through a cascade are only deleted once.
     */
    @Test
    void testDeleteAll() {
        final AidsToNavigation first = this.aidsToNavigationList.get(1);
        final AidsToNavigation cascaded = this.aidsToNavigationList.get(2);
        doReturn(Optional.of(first)).when(this.aidsToNavigationRepo).findById(first.getId());
        doReturn(Optional.of(cascaded)).when(this.aidsToNavigationRepo).findById(cascaded.getId());
        doReturn(true).when(this.entityManager).contains(first);
        doReturn(false).when(this.entityManager).contains(cascaded);

        // Perform the service call
        final List<AidsToNavigation> result = this.aidsToNavigationService.deleteAll(
                List.of(first.getId(), cascaded.getId(), first.getId()));

        // Verify the result and the repository calls
        assertEquals(2, result.size());
        assertSame(first, result.get(0));
        assertSame(cascaded, result.get(1));
        verify(this.aidsToNavigationRepo, times(1)).delete(any());
    }

    /**
     * Test that if any of the Aids to Navigation to be deleted does not exist,
     * a DataNotFoundException will be thrown and nothing will be deleted.
     */
    @Test
    void testDeleteAllNotFound() {
        final AidsToNavigation first = this.aidsToNavigationList.get(1);
        final AidsToNavigation missing = this.aidsToNavigationList.get(2);
        doReturn(Optional.of(first)).when(this.aidsToNavigationRepo).findById(first.getId());
        doReturn(Optional.empty()).when(this.aidsToNavigationRepo).findById(missing.getId());

        // Perform the service call
        assertThrows(DataNotFoundException.class, () ->
                this.aidsToNavigationService.deleteAll(List.of(first.getId(), missing.getId()))
        );

        verify(this.aidsToNavigationRepo, never()).delete(any());
    }

}
