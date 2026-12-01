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

package org.grad.eNav.atonAdminService.controllers.secom.v2;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ValidationException;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.grad.eNav.atonAdminService.models.UnLoCodeMapEntry;
import org.grad.eNav.atonAdminService.models.domain.DatasetContent;
import org.grad.eNav.atonAdminService.models.domain.s201.S201Dataset;
import org.grad.eNav.atonAdminService.services.DatasetService;
import org.grad.eNav.atonAdminService.services.UnLoCodeService;
import org.grad.eNav.atonAdminService.utils.GeometryUtils;
import org.grad.eNav.atonAdminService.utils.WKTUtils;
import org.grad.secomv2.core.interfaces.GetSummaryServiceInterface;
import org.grad.secomv2.core.models.GetSummaryResponseObject;
import org.grad.secomv2.core.models.PaginationObject;
import org.grad.secomv2.core.models.SummaryObject;
import org.grad.secomv2.core.models.enums.ContainerTypeEnum;
import org.grad.secomv2.core.models.enums.InfoStatusEnum;
import org.grad.secomv2.core.models.enums.SECOM_DataProductType;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.locationtech.jts.io.ParseException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The SECOM v2 Get Summary Service Interface Controller.
 *
 * @author Nikolaos Vastardis (email: Nikolaos.Vastardis@gla-rad.org)
 */
@Component
@Validated
@Slf4j
public class GetSummaryController implements GetSummaryServiceInterface {

    /**
     * The Dataset Service.
     */
    @Autowired
    DatasetService datasetService;

    /**
     * The UN/LOCODE Service.
     */
    @Autowired
    UnLoCodeService unLoCodeService;

    // Class Variables
    private final GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(),4326);

    /**
     * GET /api/secom/v2/dataset/summary : Returns the S-201 dataset summary
     * information, as specified by the SECOM standard.
     *
     * @param containerType the object data container type
     * @param dataProductType the object data product type
     * @param productVersion the object data product version
     * @param geometry the object geometry
     * @param unlocode the object UNLOCODE
     * @param validFrom the object valid from time
     * @param validTo the object valid to time
     * @param page the page number to be retrieved
     * @param pageSize the maximum page size
     * @return the S-201 dataset summary information
     */
    @Tag(name = "SECOM")
    @Transactional
    public ResponseEntity<GetSummaryResponseObject> getSummary(@RequestParam(value = "containerType", required = false) @Parameter(schema = @Schema(description = "Data Type requested")) ContainerTypeEnum containerType,
                                                               @RequestParam(value = "dataProductType", required = false) @Parameter(schema = @Schema(description = "Data product type name See: https://registry.iho.int/productspec/list.do (column 'Product ID')")) SECOM_DataProductType dataProductType,
                                                               @RequestParam(value = "productVersion", required = false) @Parameter(schema = @Schema(description = "S-100 based Product specification version")) String productVersion,
                                                               @RequestParam(value = "geometry", required = false) @Parameter(schema = @Schema(description = "Geometry condition for geo-located information objects as WKT LineString or Polygon", example = "POLYGON ((30 10, 40 40, 20 40, 10 20, 30 10))")) String geometry,
                                                               @RequestParam(value = "unlocode", required = false) @Pattern(regexp = "[a-zA-Z]{2} ?[a-zA-Z2-9]{3}") @Parameter(schema = @Schema(description = "See UN web page", example = "SEGOT")) String unlocode,
                                                               @RequestParam(value = "validFrom", required = false) @Parameter(schema = @Schema(implementation = String.class, description = "Time related to validity period start for information object", example = "2026-01-01T00:00:00Z")) Instant validFrom,
                                                               @RequestParam(value = "validTo", required = false) @Parameter(schema = @Schema(implementation = String.class, description = "Time related to validity period end for information object", example = "2026-12-31T00:00:00Z")) Instant validTo,
                                                               @RequestParam(value = "page", required = false) @Min(0) @Parameter(schema = @Schema(implementation = Integer.class, description = "Requested pagination page. Must be an integer >= 0. If set to 0, no items are returned, only the pagination information.", defaultValue = "1")) Integer page,
                                                               @RequestParam(value = "pageSize", required = false) @Min(0) @Parameter(schema = @Schema(implementation = Integer.class, description = "Requested pagination page size. Must be a positive integer >= 0.", defaultValue = "100")) Integer pageSize) {
        log.debug("SECOM request to get page of Dataset Summary");
        Optional.ofNullable(containerType).ifPresent(v -> log.debug("Container Type specified as: {}", containerType));
        Optional.ofNullable(dataProductType).ifPresent(v -> log.debug("Data Product Type specified as: {}", dataProductType));
        Optional.ofNullable(geometry).ifPresent(v -> log.debug("Geometry specified as: {}", geometry));
        Optional.ofNullable(unlocode).ifPresent(v -> log.debug("UNLOCODE specified as: {}", unlocode));
        Optional.ofNullable(validFrom).ifPresent(v -> log.debug("Valid From time specified as: {}", validFrom));
        Optional.ofNullable(validTo).ifPresent(v -> log.debug("Valid To time specified as: {}", validTo));

        // Init local variables
        Geometry jtsGeometry = null;
        // In SECOM, page 0 requests only the pagination information, i.e. no items
        final boolean paginationOnly = Integer.valueOf(0).equals(page);
        Pageable pageable = Optional.ofNullable(page)
                .map(p -> p == 0 ? PageRequest.of(0, 1) : PageRequest.of(p-1, Optional.ofNullable(pageSize).orElse(Integer.MAX_VALUE)))
                .map(Pageable.class::cast)
                .orElse(Pageable.unpaged());
        LocalDateTime validFromLdt = Optional.ofNullable(validFrom)
                .map(i -> LocalDateTime.ofInstant(i, ZoneId.systemDefault()))
                .orElse(null);
        LocalDateTime validToLdt = Optional.ofNullable(validTo)
                .map(i -> LocalDateTime.ofInstant(i, ZoneId.systemDefault()))
                .orElse(null);

        // Parse the arguments
        final ContainerTypeEnum reqContainerType = Optional.ofNullable(containerType)
                .orElse(ContainerTypeEnum.S100_DataSet);
        final SECOM_DataProductType reqDataProductType = Optional.ofNullable(dataProductType)
                .orElse(SECOM_DataProductType.S201);
        if(Objects.nonNull(geometry)) {
            try {
                jtsGeometry = WKTUtils.convertWKTtoGeometry(geometry);
            } catch (ParseException ex) {
                throw new ValidationException(ex.getMessage());
            }
        }
        if(Objects.nonNull(unlocode)) {
            jtsGeometry = GeometryUtils.joinGeometries(jtsGeometry, Optional.ofNullable(unlocode)
                    .map(this.unLoCodeService::getUnLoCodeMapEntry)
                    .map(UnLoCodeMapEntry::getGeometry)
                    .orElseGet(() -> this.geometryFactory.createEmpty(0)));
        }

        // We only support S-100 Datasets here
        final List<SummaryObject> summaryObjectList = new ArrayList<>();
        long totalItems = 0;
        if(reqContainerType == ContainerTypeEnum.S100_DataSet) {
            // We only support specifically S-201 Datasets
            if (reqDataProductType == SECOM_DataProductType.S201) {
                final Page<S201Dataset> result = this.datasetService.findAll(null, jtsGeometry, validFromLdt, validToLdt, Boolean.FALSE, pageable);
                totalItems = result.getTotalElements();
                result.stream()
                        .filter(dataset -> !paginationOnly)
                        .map(dataset -> {
                            // Create and populate the summary object
                            SummaryObject summaryObject = new SummaryObject();
                            summaryObject.setDataReference(dataset.getUuid());
                            summaryObject.setDataProtection(Boolean.FALSE);
                            summaryObject.setDataCompression(Boolean.FALSE);
                            summaryObject.setContainerType(reqContainerType);
                            summaryObject.setDataProductType(reqDataProductType);
                            summaryObject.setInfo_productVersion(dataset.getDatasetIdentificationInformation().getProductEdition());
                            summaryObject.setInfo_identifier(dataset.getDatasetIdentificationInformation().getDatasetFileIdentifier());
                            summaryObject.setInfo_name(dataset.getDatasetIdentificationInformation().getDatasetTitle());
                            summaryObject.setInfo_status(InfoStatusEnum.PRESENT.getValue());
                            summaryObject.setInfo_description(dataset.getDatasetIdentificationInformation().getDatasetAbstract());
                            summaryObject.setInfo_lastModifiedDate(Optional.ofNullable(dataset.getLastUpdatedAt()).map(ldt-> ldt.atZone(ZoneId.systemDefault())).map(ZonedDateTime::toInstant).orElse(null));
                            summaryObject.setInfo_size(Optional.of(dataset)
                                    .map(S201Dataset::getDatasetContent)
                                    .map(DatasetContent::getContentLength)
                                    .map(BigInteger::longValue)
                                    .orElse(BigInteger.ZERO.longValue()));

                            // And return the summary object
                            return summaryObject;
                        })
                        .forEach(summaryObjectList::add);
            }
        }

        // Start building the response
        final GetSummaryResponseObject getSummaryResponseObject = new GetSummaryResponseObject();
        getSummaryResponseObject.setSummaryObject(summaryObjectList);
        getSummaryResponseObject.setPagination(new PaginationObject(
                paginationOnly ? Math.toIntExact(totalItems) : summaryObjectList.size(),
                Optional.ofNullable(pageSize).orElse(Integer.MAX_VALUE)));

        // And return the Get Summary Response Object
        return ResponseEntity.ok(getSummaryResponseObject);
    }

}
