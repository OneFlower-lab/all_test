package cn.itcast.backproject.module.redis;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.GeoCoordinate;
import redis.clients.jedis.args.GeoUnit;
import redis.clients.jedis.params.GeoRadiusParam;
import redis.clients.jedis.resps.GeoRadiusResponse;

import java.util.*;

/**
 * Redis GEO地理位置测试
 * 
 * 【GEO适用场景】
 * - 附近的人/商家/门店
 * - 滴滴/美团等LBS服务
 * - 地理位置距离计算
 * 
 * 【原理】
 * Redis GEO使用ZSet存储，地理位置转成52位Geohash编码
 * 支持：添加坐标、计算距离、范围内搜索
 * 
 * ========================================
 * 【企业场景1：附近门店查询】
 * 场景：用户打开APP，查看附近1公里内的门店
 * 实现：
 *   - 添加门店：GEOADD stores:beijing 116.397 39.908 "store-001"
 *   - 附近搜索：GEORADIUS stores:beijing 116.397 39.908 1 km WITHDIST ASC COUNT 20
 * 
 * 【企业场景2：计算配送距离】
 * 场景：下单时计算用户到门店的距离，估算配送时间
 * 实现：
 *   - 计算距离：GEODIST stores:beijing:store-001 user:location:1001 km
 * 
 * 【企业场景3：外卖小哥位置追踪】
 * 场景：实时更新骑手位置，查看骑手距商家的距离
 * 实现：
 *   - 更新位置：GEOADD rider:locations 116.397 39.908 "rider-001"
 *   - 计算距离：GEODIST rider:locations rider-001 merchant-001 m
 */
public class RedisGeoTest {
    
    private static final String REDIS_HOST = System.getenv("REDIS_HOST") != null 
        ? System.getenv("REDIS_HOST") : "localhost";
    private static final int REDIS_PORT = System.getenv("REDIS_PORT") != null 
        ? Integer.parseInt(System.getenv("REDIS_PORT")) : 6379;
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Redis GEO地理位置测试 ===\n");
        
        JedisPool jedisPool = new JedisPool(REDIS_HOST, REDIS_PORT);
        
        // ========== 基础操作 ==========
        System.out.println("========== 基础操作 ==========");
        geoBasicDemo(jedisPool);
        
        // ========== 附近门店场景 ==========
        System.out.println("\n========== 附近门店查询 ==========");
        nearbyStoreDemo(jedisPool);
        
        // ========== 配送距离计算 ==========
        System.out.println("\n========== 配送距离计算 ==========");
        deliveryDistanceDemo(jedisPool);
        
        // ========== GEO命令 ==========
        System.out.println("\n========== GEO命令速查 ==========");
        System.out.println("GEOADD key longitude latitude member [longitude latitude member ...]");
        System.out.println("GEOPOS key member [member ...]");
        System.out.println("GEODIST key member1 member2 [m|km|ft|mi]");
        System.out.println("GEORADIUS key longitude latitude radius unit [WITHDIST] [WITHCOORD] [COUNT count] [ASC|DESC]");
        System.out.println("GEORADIUSBYMEMBER key member radius unit [WITHDIST] [WITHCOORD] [COUNT count] [ASC|DESC]");
        System.out.println("GEOHASH key member [member ...]");
        
        jedisPool.close();
    }
    
    /**
     * GEO基础操作演示
     */
    private static void geoBasicDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String geoKey = "test:geo";
            jedis.del(geoKey);
            
            // 模拟：北京市内几个地标
            // 经纬度格式：经度 longitude, 纬度 latitude
            // 注意：Redis是 longitude latitude 顺序，不是 lat lng
            Map<String, GeoCoordinate> locations = new HashMap<>();
            locations.put("天安门", new GeoCoordinate(116.397128, 39.916527));
            locations.put("故宫", new GeoCoordinate(116.403389, 39.924091));
            locations.put("国贸", new GeoCoordinate(116.456802, 39.909423));
            locations.put("中关村", new GeoCoordinate(116.317717, 39.988438));
            locations.put("望京", new GeoCoordinate(116.470024, 40.007447));
            
            // GEOADD 添加地理位置
            System.out.println("1. 添加地理位置:");
            for (Map.Entry<String, GeoCoordinate> entry : locations.entrySet()) {
                jedis.geoadd(geoKey, entry.getValue().getLongitude(), 
                            entry.getValue().getLatitude(), entry.getKey());
                System.out.println("   " + entry.getKey() + ": " + 
                                  entry.getValue().getLongitude() + ", " + 
                                  entry.getValue().getLatitude());
            }
            
            // GEOPOS 查询位置
            System.out.println("\n2. 查询故宫位置:");
            List<GeoCoordinate> coords = jedis.geopos(geoKey, "故宫");
            if (coords != null && !coords.isEmpty() && coords.get(0) != null) {
                GeoCoordinate c = coords.get(0);
                System.out.println("   经度: " + c.getLongitude() + ", 纬度: " + c.getLatitude());
            }
            
            // GEODIST 计算距离
            System.out.println("\n3. 计算天安门到故宫的距离:");
            Double dist = jedis.geodist(geoKey, "天安门", "故宫", GeoUnit.M);
            System.out.println("   距离: " + dist + " 米");

            Double dist2 = jedis.geodist(geoKey, "天安门", "国贸", GeoUnit.KM);
            System.out.println("   天安门到国贸: " + dist2 + " 公里");

            // GEODIST 支持单位
            System.out.println("\n4. 不同单位:");
            System.out.println("   m(米): " + jedis.geodist(geoKey, "天安门", "中关村", GeoUnit.M) + "m");
            System.out.println("   km(公里): " + jedis.geodist(geoKey, "天安门", "中关村", GeoUnit.KM) + "km");
            System.out.println("   mi(英里): " + jedis.geodist(geoKey, "天安门", "中关村", GeoUnit.MI) + "mi");
            System.out.println("   ft(英尺): " + jedis.geodist(geoKey, "天安门", "中关村", GeoUnit.FT) + "ft");
        }
    }
    
    /**
     * 场景：附近门店查询
     * 
     * 【GEORADIUS参数】
     * WITHDIST: 返回距离
     * WITHCOORD: 返回坐标
     * ASC|DESC: 按距离排序
     * COUNT: 限制返回数量
     * 
     * 【使用注意】
     * - 适合低频查询，高频用本地索引（如Lucene）
     * - 范围不宜太大（建议<10km）
     */
    private static void nearbyStoreDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String storesKey = "stores:beijing";
            jedis.del(storesKey);
            
            // 模拟：添加一批门店
            Map<String, GeoCoordinate> stores = new LinkedHashMap<>();
            stores.put("门店-国贸店", new GeoCoordinate(116.456802, 39.909423));
            stores.put("门店-三里屯店", new GeoCoordinate(116.448792, 39.937028));
            stores.put("门店-望京店", new GeoCoordinate(116.470024, 40.007447));
            stores.put("门店-中关村店", new GeoCoordinate(116.317717, 39.988438));
            stores.put("门店-五道口店", new GeoCoordinate(116.314940, 39.999407));
            stores.put("门店-西单店", new GeoCoordinate(116.372540, 39.913540));
            stores.put("门店-王府井店", new GeoCoordinate(116.415230, 39.914330));
            stores.put("门店-通州店", new GeoCoordinate(116.656830, 39.909910)); // 较远
            
            System.out.println("1. 添加" + stores.size() + "家门店:");
            for (Map.Entry<String, GeoCoordinate> entry : stores.entrySet()) {
                jedis.geoadd(storesKey, entry.getValue().getLongitude(), 
                            entry.getValue().getLatitude(), entry.getKey());
            }
            
            // 模拟用户位置：国贸桥附近
            double userLng = 116.460000;
            double userLat = 39.910000;
            System.out.println("\n2. 用户位置: 经度" + userLng + ", 纬度" + userLat);
            
            // 查询附近500米内的门店
            System.out.println("\n3. 查询附近500米门店:");
            List<GeoRadiusResponse> nearby500 = jedis.georadius(storesKey, userLng, userLat,
                                                                 500, GeoUnit.M,
                                                                 GeoRadiusParam.geoRadiusParam().withDist());
            System.out.println("   500米内: " + nearby500.size() + "家");
            for (GeoRadiusResponse r : nearby500) {
                System.out.println("   - " + r.getMemberByString() + " (距离" +
                                  String.format("%.1f", r.getDistance()) + "米)");
            }

            // 查询附近3公里内的门店
            System.out.println("\n4. 查询附近3公里门店:");
            List<GeoRadiusResponse> nearby3km = jedis.georadius(storesKey, userLng, userLat,
                                                               3, GeoUnit.KM,
                                                               GeoRadiusParam.geoRadiusParam().withDist().sortAscending());
            System.out.println("   3公里内: " + nearby3km.size() + "家");
            for (GeoRadiusResponse r : nearby3km) {
                System.out.println("   - " + r.getMemberByString() + " (距离" +
                                  String.format("%.1f", r.getDistance()) + "公里)");
            }

            // 查询附近5公里，按距离排序取前3
            System.out.println("\n5. 查询附近5公里内最近的3家:");
            List<GeoRadiusResponse> nearest3 = jedis.georadius(storesKey, userLng, userLat,
                                                               5, GeoUnit.KM,
                                                               GeoRadiusParam.geoRadiusParam().withDist().withCoord().sortAscending().count(3));
            for (GeoRadiusResponse r : nearest3) {
                System.out.println("   - " + r.getMemberByString() +
                                  " (距离" + String.format("%.1f", r.getDistance()) + "km)" +
                                  " 坐标:(" + r.getCoordinate().getLongitude() + "," +
                                  r.getCoordinate().getLatitude() + ")");
            }
        }
    }
    
    /**
     * 场景：配送距离计算
     * 
     * 【应用】
     * 1. 计算用户到门店距离，估算配送时间
     * 2. 计算骑手当前位置到商家的距离
     * 3. 筛选配送范围内的门店
     */
    private static void deliveryDistanceDemo(JedisPool jedisPool) {
        try (Jedis jedis = jedisPool.getResource()) {
            String locationsKey = "delivery:locations";
            jedis.del(locationsKey);
            
            // 模拟：设置商家和骑手位置
            System.out.println("1. 设置配送相关位置:");
            jedis.geoadd(locationsKey, 116.397128, 39.916527, "merchant:001"); // 商家A
            jedis.geoadd(locationsKey, 116.456802, 39.909423, "rider:001"); // 骑手A
            jedis.geoadd(locationsKey, 116.460000, 39.910000, "user:001"); // 用户A
            
            // 计算商家到骑手的距离
            System.out.println("\n2. 商家到骑手距离:");
            Double m2rDist = jedis.geodist(locationsKey, "merchant:001", "rider:001", GeoUnit.M);
            System.out.println("   商家A -> 骑手A: " + m2rDist + " 米");

            // 计算骑手到用户的距离
            System.out.println("\n3. 骑手到用户距离:");
            Double r2uDist = jedis.geodist(locationsKey, "rider:001", "user:001", GeoUnit.M);
            System.out.println("   骑手A -> 用户A: " + r2uDist + " 米");

            // 计算总配送距离
            System.out.println("\n4. 总配送距离估算:");
            double totalDist = m2rDist + r2uDist;
            System.out.println("   商家 -> 骑手 -> 用户: " + String.format("%.1f", totalDist) + " 米");
            
            // 估算配送时间（假设骑手速度3m/s，即10.8km/h，包含等红绿灯）
            int estimatedTimeSec = (int)(totalDist / 2.5); // 考虑城市配送较慢
            int minutes = estimatedTimeSec / 60;
            System.out.println("   预计配送时间: " + minutes + " 分钟");
            
            // 查询5公里内的骑手（用于派单）
            System.out.println("\n5. 查询商家5公里内的骑手:");
            List<GeoRadiusResponse> nearbyRiders = jedis.georadius(locationsKey,
                                                                   116.397128, 39.916527,
                                                                   5, GeoUnit.KM,
                                                                   GeoRadiusParam.geoRadiusParam().withDist());
            for (GeoRadiusResponse r : nearbyRiders) {
                String member = r.getMemberByString();
                if (member.startsWith("rider:")) {
                    System.out.println("   - " + member + " (距离" + 
                                      String.format("%.1f", r.getDistance()) + "km)");
                }
            }
        }
    }
}
