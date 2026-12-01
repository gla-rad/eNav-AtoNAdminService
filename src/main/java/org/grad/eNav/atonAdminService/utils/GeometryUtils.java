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

package org.grad.eNav.atonAdminService.utils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.io.geojson.GeoJsonWriter;

import java.util.Optional;

/**
 * The Geometry Utils Class.
 *
 * This utility class contains various methods that can be used to easily
 * manage geometries and deal their relevant operations.
 *
 * @author Nikolaos Vastardis (email: Nikolaos.Vastardis@gla-rad.org)
 */
public class GeometryUtils {

    /**
     * Translates the provided JTS geometry into its GeoJSON representation,
     * to be used by the Elasticsearch geo_shape fields and queries. GeoJSON is
     * preferred over WKT, as JTS writes multi-points with each point wrapped in
     * its own parentheses, i.e. MULTIPOINT ((x y), (x y)), which the
     * Elasticsearch WKT parser does not reliably accept.
     *
     * @param geometry the geometry to be translated
     * @return the GeoJSON of the geometry, or null if not provided or empty
     */
    public static JsonObject toGeoJson(Geometry geometry) {
        if(geometry == null || geometry.isEmpty()) {
            return null;
        }
        final GeoJsonWriter writer = new GeoJsonWriter();
        writer.setEncodeCRS(false);
        writer.setForceCCW(true);
        return JsonParser.parseString(writer.write(geometry)).getAsJsonObject();
    }

    /**
     * Creates the JSON for an Elasticsearch
     * <a href="https://www.elastic.co/guide/en/elasticsearch/reference/current/query-dsl-geo-shape-query.html">geo_shape</a>
     * query that matches all the documents whose geometry, indexed under the
     * provided field, intersects with the provided geometry. The result can be
     * fed directly to the Hibernate Search Elasticsearch extension through the
     * {@code fromJson} predicate. An empty geometry intersects with nothing so
     * it results in a match_none query.
     *
     * @param fieldName the name of the indexed geo_shape field
     * @param geometry  the geometry that the results should intersect with
     * @return the query as a JSON object, or null if no geometry is provided
     */
    public static JsonObject geoShapeIntersectsQuery(String fieldName, Geometry geometry) {
        if(geometry == null) {
            return null;
        }
        final JsonObject query = new JsonObject();
        final JsonObject geoJson = toGeoJson(geometry);
        if(geoJson == null) {
            query.add("match_none", new JsonObject());
            return query;
        }
        final JsonObject shape = new JsonObject();
        shape.add("shape", geoJson);
        shape.addProperty("relation", "intersects");
        final JsonObject field = new JsonObject();
        field.add(fieldName, shape);
        query.add("geo_shape", field);
        return query;
    }

    /**
     * A helper function to simplify the joining of geometries without troubling
     * ourselves for the null checking... which is a pain.
     *
     * @param geometries the geometries variable argument
     * @return the resulting joined geometry
     */
    public static Geometry joinGeometries(Geometry... geometries) {
        Geometry result = null;
        for(Geometry geometry : geometries) {
            if(result == null && geometry == null) {
                result = null;
            } else if(result == null || geometry == null) {
                result = Optional.ofNullable(result).orElse(geometry);
            } else {
                result = result.union(geometry);
            }
        }
        return result;
    }
}
