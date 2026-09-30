package com.selim.agent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.selim.agent.exception.AgentException;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class DashboardToolExecutor {

    private static final Set<String> ALLOWED_TOOLS = Set.of(
            "get_dashboard_stats",
            "list_lines",
            "get_line",
            "list_line_barcodes",
            "list_barcodes",
            "list_plcs",
            "get_plc"
    );

    private final DashboardApiClient dashboardApiClient;
    private final ObjectMapper objectMapper;

    public DashboardToolExecutor(
            DashboardApiClient dashboardApiClient,
            ObjectMapper objectMapper
    ) {
        this.dashboardApiClient = dashboardApiClient;
        this.objectMapper = objectMapper;
    }

    public Set<String> allowedToolNames() {
        return ALLOWED_TOOLS;
    }

    public ArrayNode definitions() {
        ArrayNode tools = objectMapper.createArrayNode();

        tools.add(tool(
                "get_dashboard_stats",
                "Dashboard'daki güncel toplam hat, çalışan/duran hat, PLC ile toplam, başarılı (SENT), başarısız (ERROR) ve bekleyen (NEW) barkod sayılarını getirir.",
                objectMapper.createObjectNode(),
                List.of()
        ));

        ObjectNode paging = objectMapper.createObjectNode();
        paging.set("page", integerProperty("Sıfır tabanlı sayfa numarası.", 0, null));
        paging.set("size", integerProperty("Sayfadaki kayıt sayısı; 1-100.", 1, 100));
        tools.add(tool("list_lines", "Üretim hatlarını güncel durumlarıyla sayfalı listeler.", paging, List.of()));

        ObjectNode lineId = objectMapper.createObjectNode();
        lineId.set("line_id", stringProperty("Okunacak üretim hattının kimliği."));
        tools.add(tool("get_line", "Tek bir üretim hattının güncel ayrıntısını getirir.", lineId, List.of("line_id")));

        ObjectNode lineBarcodes = objectMapper.createObjectNode();
        lineBarcodes.set("line_id", stringProperty("Üretim hattının kimliği."));
        lineBarcodes.set("page", integerProperty("Sıfır tabanlı sayfa numarası.", 0, null));
        lineBarcodes.set("size", integerProperty("Sayfadaki kayıt sayısı; 1-100.", 1, 100));
        lineBarcodes.set("search", stringProperty("İsteğe bağlı barkod arama metni."));
        lineBarcodes.set("status", stringProperty("İsteğe bağlı barkod durum filtresi."));
        tools.add(tool(
                "list_line_barcodes",
                "Belirli bir üretim hattındaki barkodları arama ve durum filtresiyle listeler.",
                lineBarcodes,
                List.of("line_id")
        ));

        ObjectNode barcodes = objectMapper.createObjectNode();
        barcodes.set("page", integerProperty("Sıfır tabanlı sayfa numarası.", 0, null));
        barcodes.set("size", integerProperty("Sayfadaki kayıt sayısı; 1-100.", 1, 100));
        barcodes.set("search", stringProperty("İsteğe bağlı barkod arama metni."));
        barcodes.set("status", stringProperty("İsteğe bağlı barkod durum filtresi."));
        barcodes.set("line_id", stringProperty("İsteğe bağlı üretim hattı filtresi."));
        tools.add(tool(
                "list_barcodes",
                "Tüm barkodları arama, durum ve üretim hattı filtreleriyle sayfalı listeler.",
                barcodes,
                List.of()
        ));

        tools.add(tool("list_plcs", "PLC'leri güncel durumlarıyla sayfalı listeler.", paging.deepCopy(), List.of()));

        ObjectNode plcId = objectMapper.createObjectNode();
        plcId.set("plc_id", stringProperty("Okunacak PLC'nin kimliği."));
        tools.add(tool("get_plc", "Tek bir PLC'nin güncel ayrıntısını getirir.", plcId, List.of("plc_id")));

        return tools;
    }

    public JsonNode execute(String toolName, String rawArguments) {
        if (!ALLOWED_TOOLS.contains(toolName)) {
            throw new AgentException("Model izin verilmeyen bir araç çağırmayı denedi: " + toolName);
        }

        JsonNode arguments = parseArguments(rawArguments);
        return switch (toolName) {
            case "get_dashboard_stats" -> dashboardApiClient.get("/api/v1/dashboard/stats");
            case "list_lines" -> dashboardApiClient.get(
                    "/api/v1/lines" + query(pagingArguments(arguments))
            );
            case "get_line" -> dashboardApiClient.get(
                    "/api/v1/lines/" + pathSegment(requiredString(arguments, "line_id"))
            );
            case "list_line_barcodes" -> dashboardApiClient.get(
                    "/api/v1/lines/" + pathSegment(requiredString(arguments, "line_id"))
                            + "/barcodes" + query(barcodeArguments(arguments, false))
            );
            case "list_barcodes" -> dashboardApiClient.get(
                    "/api/v1/barcodes" + query(barcodeArguments(arguments, true))
            );
            case "list_plcs" -> dashboardApiClient.get(
                    "/api/v1/plcs" + query(pagingArguments(arguments))
            );
            case "get_plc" -> dashboardApiClient.get(
                    "/api/v1/plcs/" + pathSegment(requiredString(arguments, "plc_id"))
            );
            default -> throw new AgentException("Bilinmeyen araç.");
        };
    }

    private JsonNode parseArguments(String rawArguments) {
        try {
            if (rawArguments == null || rawArguments.isBlank()) {
                return objectMapper.createObjectNode();
            }
            JsonNode parsed = objectMapper.readTree(rawArguments);
            if (!parsed.isObject()) {
                throw new AgentException("Araç parametreleri JSON nesnesi olmalıdır.");
            }
            return parsed;
        } catch (AgentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AgentException("Model geçersiz araç parametreleri üretti.", exception);
        }
    }

    private Map<String, String> pagingArguments(JsonNode arguments) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("page", Integer.toString(integer(arguments, "page", 0, 0, Integer.MAX_VALUE)));
        values.put("size", Integer.toString(integer(arguments, "size", 20, 1, 100)));
        return values;
    }

    private Map<String, String> barcodeArguments(JsonNode arguments, boolean includeLineId) {
        Map<String, String> values = pagingArguments(arguments);
        optionalString(arguments, "search", 100).ifPresent(value -> values.put("search", value));
        optionalString(arguments, "status", 50).ifPresent(value -> values.put("status", value));
        if (includeLineId) {
            optionalString(arguments, "line_id", 100).ifPresent(value -> values.put("lineId", value));
        }
        return values;
    }

    private int integer(JsonNode arguments, String name, int fallback, int minimum, int maximum) {
        JsonNode value = arguments.get(name);
        if (value == null || value.isNull()) {
            return fallback;
        }
        if (!value.canConvertToInt()) {
            throw new AgentException(name + " tam sayı olmalıdır.");
        }
        int number = value.asInt();
        if (number < minimum || number > maximum) {
            throw new AgentException(name + " izin verilen aralığın dışında.");
        }
        return number;
    }

    private String requiredString(JsonNode arguments, String name) {
        return optionalString(arguments, name, 100)
                .orElseThrow(() -> new AgentException(name + " zorunludur."));
    }

    private java.util.Optional<String> optionalString(JsonNode arguments, String name, int maximumLength) {
        JsonNode value = arguments.get(name);
        if (value == null || value.isNull()) {
            return java.util.Optional.empty();
        }
        if (!value.isTextual()) {
            throw new AgentException(name + " metin olmalıdır.");
        }
        String text = value.asText().trim();
        if (text.isEmpty()) {
            return java.util.Optional.empty();
        }
        if (text.length() > maximumLength || text.chars().anyMatch(Character::isISOControl)) {
            throw new AgentException(name + " geçersiz veya çok uzun.");
        }
        return java.util.Optional.of(text);
    }

    private String query(Map<String, String> values) {
        if (values.isEmpty()) {
            return "";
        }
        List<String> pairs = new ArrayList<>();
        values.forEach((key, value) -> pairs.add(urlEncode(key) + "=" + urlEncode(value)));
        return "?" + String.join("&", pairs);
    }

    private String pathSegment(String value) {
        return urlEncode(value).replace("+", "%20");
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private ObjectNode tool(
            String name,
            String description,
            ObjectNode properties,
            List<String> required
    ) {
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        schema.set("properties", properties);
        schema.put("additionalProperties", false);
        ArrayNode requiredArray = schema.putArray("required");
        required.forEach(requiredArray::add);

        ObjectNode function = objectMapper.createObjectNode();
        function.put("name", name);
        function.put("description", description);
        function.set("parameters", schema);

        ObjectNode wrapper = objectMapper.createObjectNode();
        wrapper.put("type", "function");
        wrapper.set("function", function);
        return wrapper;
    }

    private ObjectNode stringProperty(String description) {
        ObjectNode property = objectMapper.createObjectNode();
        property.put("type", "string");
        property.put("description", description);
        return property;
    }

    private ObjectNode integerProperty(String description, Integer minimum, Integer maximum) {
        ObjectNode property = objectMapper.createObjectNode();
        property.put("type", "integer");
        property.put("description", description);
        if (minimum != null) {
            property.put("minimum", minimum);
        }
        if (maximum != null) {
            property.put("maximum", maximum);
        }
        return property;
    }
}
