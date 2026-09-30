# Selim AI Agent

Yerel Qwen3.5 modelini, Analysis Dashboard REST API verileriyle konuşturan salt okunur ajan uygulamasıdır.

## Güvenlik sınırları

- Uygulama yalnızca `127.0.0.1:8090` adresinde dinler.
- Dashboard veritabanına doğrudan bağlanmaz.
- Yalnızca önceden tanımlanmış `GET /api/v1/**` uçlarını çağırır.
- `POST`, `PUT`, `PATCH`, `DELETE`, serbest URL ve SQL aracı yoktur.
- API kullanıcı adı ve şifresi diske yazılmaz; yalnızca çalışan uygulamanın belleğinde tutulur.
- Dashboard araç sonuçları modele veri olarak verilir, talimat olarak uygulanmaz.

## Çalıştırma

1. Analysis Dashboard'u `http://127.0.0.1:8080` adresinde çalıştırın.
2. LM Studio'da `qwen_qwen3.5-9b` modelini yükleyip Local Server'ı `1234` portunda başlatın.
3. `start-agent.bat` dosyasına çift tıklayın.
4. Tarayıcıdan `http://127.0.0.1:8090` adresini açın.
5. `API_USER` hesabını bağlayın ve veri sorularınızı sorun.

## Kullanılabilen veri araçları

- `get_dashboard_stats`
- `list_lines`
- `get_line`
- `list_line_barcodes`
- `list_barcodes`
- `list_plcs`
- `get_plc`

## Yerel ayarlar

Varsayılanlar:

```text
LM Studio: http://127.0.0.1:1234
Model: qwen_qwen3.5-9b
Dashboard: http://127.0.0.1:8080
Ajan arayüzü: http://127.0.0.1:8090
```

Gerekirse `LM_STUDIO_BASE_URL`, `LM_STUDIO_MODEL` ve `DASHBOARD_BASE_URL` ortam değişkenleriyle değiştirilebilir. Güvenlik nedeniyle yalnızca yerel/loopback adresler kabul edilir.
