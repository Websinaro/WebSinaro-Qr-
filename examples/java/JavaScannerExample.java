import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.view.PreviewView;
import com.websinaro.qr.core.model.QrCameraFacing;
import com.websinaro.qr.core.model.QrConfig;
import com.websinaro.qr.core.model.QrFormat;
import com.websinaro.qr.core.model.QrPayload;
import com.websinaro.qr.core.model.QrScanMode;
import com.websinaro.qr.sdk.QrScanner;
import java.util.EnumSet;

/**
 * Reference Java integration for WebSinaro QR SDK.
 */
public class JavaScannerExample {

    private QrScanner scanner;

    public void attachScanner(AppCompatActivity activity, PreviewView previewView) {
        QrConfig config = QrConfig.builder()
                .setSupportedFormats(EnumSet.of(QrFormat.QR_CODE, QrFormat.EAN_13))
                .setScanMode(QrScanMode.CONTINUOUS)
                .setCameraFacing(QrCameraFacing.BACK)
                .setDuplicateTimeoutMs(1500L)
                .setEnableDuplicateFilter(true)
                .setEnableAutoFocus(true)
                .setEnableTapToFocus(true)
                .build();

        scanner = new QrScanner(activity, activity, previewView, config)
                .setErrorListener(error ->
                        System.err.println(error.getCode().getWireName() + ": " + error.getMessage()))
                .setStateListener(state ->
                        System.out.println("Scanner state: " + state.getWireName()));

        scanner.start(result -> {
            System.out.println("Raw content: " + result.getContent());
            System.out.println("Type: " + result.getType());

            QrPayload payload = result.getPayload();
            if (payload instanceof QrPayload.Wifi) {
                QrPayload.Wifi wifi = (QrPayload.Wifi) payload;
                System.out.println("Wi-Fi SSID: " + wifi.getSsid());
            } else if (payload instanceof QrPayload.Url) {
                QrPayload.Url url = (QrPayload.Url) payload;
                System.out.println("URL host: " + url.getHost());
            }
        });
    }

    public void toggleTorch(boolean enabled) {
        if (scanner != null) {
            scanner.setTorch(enabled);
        }
    }

    public void switchCamera() {
        if (scanner != null) {
            scanner.switchCamera();
        }
    }

    public void cleanup() {
        if (scanner != null) {
            scanner.stop();
            scanner.release();
            scanner = null;
        }
    }
}
