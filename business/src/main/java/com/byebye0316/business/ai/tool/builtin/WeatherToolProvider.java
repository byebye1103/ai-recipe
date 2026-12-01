package com.byebye0316.business.ai.tool.builtin;

import com.byebye0316.common.ai.tool.builtin.BuiltinToolProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 天气查询内置工具：接 Open-Meteo 免费接口（无需 API Key）。
 * <p>注意 @Tool name 必须与 sys_tool.code（weather_query）一致，注册表按此关联。
 */
@Slf4j
@Component
public class WeatherToolProvider implements BuiltinToolProvider {

    private static final String GEOCODE_URL =
            "https://geocoding-api.open-meteo.com/v1/search?name={city}&count=5&language=zh&format=json";
    private static final String FORECAST_URL =
            "https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}"
            + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code"
            + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum"
            + "&timezone=auto&forecast_days=3";

    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public WeatherToolProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Tool(name = "weather_query", description = "查询指定城市的实时天气与未来三天预报")
    public String query(
            @ToolParam(description = "城市名称，如：南阳、北京") String city) {
        if (!StringUtils.hasText(city)) {
            return "{\"error\":\"缺少参数 city（城市名称）\"}";
        }
        try {
            JsonNode location = geocodeBest(city.trim());
            if (location == null) {
                return "{\"error\":\"未找到城市：" + city + "\"}";
            }
            JsonNode forecast = objectMapper.readTree(restClient.get()
                    .uri(FORECAST_URL,
                         location.path("latitude").asText(),
                         location.path("longitude").asText())
                    .retrieve().body(String.class));
            return objectMapper.writeValueAsString(buildResult(location, forecast));
        } catch (Exception exception) {
            return "{\"error\":\"天气查询失败：" + exception.getMessage() + "\"}";
        }
    }

    /**
     * 地理编码：原名与“市”后缀各查一次，合并候选按人口取最大，
     * 避免“南阳”这类重名地名命中乡镇（河南南阳市人口 181 万远大于同名乡镇）。
     */
    private JsonNode geocodeBest(String city) {
        List<JsonNode> candidates = new ArrayList<>();
        collectResults(candidates, city);
        if (!city.endsWith("市")) {
            collectResults(candidates, city + "市");
        }
        return candidates.stream()
                .max(Comparator.comparingLong(node -> node.path("population").asLong(0L)))
                .orElse(null);
    }

    private void collectResults(List<JsonNode> candidates, String name) {
        try {
            JsonNode results = objectMapper.readTree(restClient.get()
                            .uri(GEOCODE_URL, name).retrieve().body(String.class))
                    .path("results");
            if (results.isArray()) {
                results.forEach(candidates::add);
            }
        } catch (Exception exception) {
            // 单次查询失败不阻断，另一查询可能命中；但需留痕便于排查
            log.warn("天气地理编码查询失败，已跳过候选[{}]：{}", name, exception.getMessage());
        }
    }

    private Map<String, Object> buildResult(JsonNode location, JsonNode forecast) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", location.path("name").asText());
        result.put("province", location.path("admin1").asText());

        JsonNode current = forecast.path("current");
        Map<String, Object> now = new LinkedHashMap<>();
        now.put("time", current.path("time").asText());
        now.put("temperature", current.path("temperature_2m").asText() + "℃");
        now.put("feelsLike", current.path("apparent_temperature").asText() + "℃");
        now.put("humidity", current.path("relative_humidity_2m").asText() + "%");
        now.put("windSpeed", current.path("wind_speed_10m").asText() + "km/h");
        now.put("weather", describe(current.path("weather_code").asInt()));
        result.put("current", now);

        JsonNode daily = forecast.path("daily");
        List<Map<String, String>> days = new ArrayList<>();
        for (int index = 0; index < daily.path("time").size(); index++) {
            Map<String, String> day = new LinkedHashMap<>();
            day.put("date", daily.path("time").path(index).asText());
            day.put("weather", describe(daily.path("weather_code").path(index).asInt()));
            day.put("max", daily.path("temperature_2m_max").path(index).asText() + "℃");
            day.put("min", daily.path("temperature_2m_min").path(index).asText() + "℃");
            day.put("precipitation", daily.path("precipitation_sum").path(index).asText() + "mm");
            days.add(day);
        }
        result.put("forecast", days);
        return result;
    }

    /** WMO 天气代码中文描述 */
    private String describe(int code) {
        return switch (code) {
            case 0 -> "晴";
            case 1 -> "基本晴朗";
            case 2 -> "多云";
            case 3 -> "阴";
            case 45, 48 -> "雾";
            case 51, 53, 55 -> "毛毛雨";
            case 56, 57 -> "冻毛毛雨";
            case 61 -> "小雨";
            case 63 -> "中雨";
            case 65 -> "大雨";
            case 66, 67 -> "冻雨";
            case 71 -> "小雪";
            case 73 -> "中雪";
            case 75 -> "大雪";
            case 77 -> "雪粒";
            case 80 -> "小阵雨";
            case 81 -> "阵雨";
            case 82 -> "强阵雨";
            case 85, 86 -> "阵雪";
            case 95 -> "雷阵雨";
            case 96, 99 -> "雷阵雨伴冰雹";
            default -> "天气代码 " + code;
        };
    }
}
