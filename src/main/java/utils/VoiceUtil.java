package utils;

import com.jacob.activeX.ActiveXComponent;
import com.jacob.com.Dispatch;
import com.jacob.com.Variant;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * jacob语音播报工具，用于叫号语音播放
 *
 * <h3>DLL配置说明（换电脑无声请检查此处）</h3>
 * <pre>
 * 依赖文件：
 *   - lib/jacob.jar（classpath中）
 *   - jacob-1.21-x64.dll（64位JVM使用）
 *   - jacob-1.21-x86.dll（32位JVM使用）
 *
 * DLL放置方式（任选其一，推荐方式3）：
 *   方式1: 将对应DLL放入 JDK/jre/bin 目录
 *   方式2: 启动时添加VM参数 -Djava.library.path=.
 *   方式3: 将DLL放在项目根目录，程序自动检测JVM架构并加载（当前实现）
 *
 * 无声排查清单：
 *   ① JVM架构与DLL是否匹配（32位JVM需要x86.dll，64位JVM需要x64.dll）
 *      查看JVM架构: System.getProperty("os.arch") → "x86"=32位 / "amd64"=64位
 *      注意：64位操作系统上也可以安装32位JDK，必须以JVM架构为准！
 *   ② Windows是否安装了SAPI语音引擎
 *      （控制面板 → 语音识别 → 文本到语音转换，确认有可用语音）
 *   ③ DLL是否在java.library.path能找到的路径中
 * </pre>
 *
 * <h3>关键设计</h3>
 * - COM voice 对象在专用语音线程上创建，避免跨线程 STA marshaling 导致串行化
 * - SVSFlagsAsync(1) 异步播报，立即返回不阻塞
 * - 单线程执行器保证语音不重叠
 */
public class VoiceUtil {

    // 标记DLL是否加载成功（在静态初始化块中设置，必须声明在static块之前）
    private static volatile boolean dllLoaded = false;

    // ==================== 静态初始化：根据JVM架构自动加载对应DLL ====================
    static {
        // 获取JVM架构（注意：是JVM架构而非操作系统架构）
        String jvmArch = System.getProperty("os.arch");
        boolean is64Bit = jvmArch != null && (jvmArch.contains("64") || jvmArch.contains("amd64"));

        // Jacob库名（不含.dll后缀，供System.loadLibrary使用）
        String libName = is64Bit ? "jacob-1.21-x64" : "jacob-1.21-x86";
        String dllFileName = libName + ".dll";

        // 第一步：尝试从java.library.path加载（方式1：DLL在JDK/bin目录）
        try {
            System.loadLibrary(libName);
            dllLoaded = true;
            LogUtil.info("Jacob DLL已从java.library.path加载: " + libName);
        } catch (UnsatisfiedLinkError e1) {
            // 未在java.library.path中找到，尝试显式路径加载
        }

        // 第二步：java.library.path中找不到，从项目目录显式加载（方式3：自动检测）
        if (!dllLoaded) {
            String[] searchPaths = {
                    dllFileName,                                                   // 当前工作目录
                    System.getProperty("user.dir") + File.separator + dllFileName, // user.dir
                    System.getProperty("java.home") + File.separator + "bin"       // JDK/bin
                            + File.separator + dllFileName,
            };

            for (String path : searchPaths) {
                try {
                    File dllFile = new File(path);
                    if (dllFile.exists()) {
                        System.load(dllFile.getAbsolutePath());
                        dllLoaded = true;
                        LogUtil.info("Jacob DLL已从路径加载: " + dllFile.getAbsolutePath());
                        break;
                    }
                } catch (UnsatisfiedLinkError e2) {
                    // 继续尝试下一个路径
                }
            }
        }

        // 第三步：全部失败，打印明确的排查指引
        if (!dllLoaded) {
            System.err.println("============================================================");
            System.err.println("[VoiceUtil] 无法加载 Jacob DLL: " + dllFileName);
            System.err.println("[VoiceUtil] JVM架构: " + jvmArch
                    + " -> 需要" + (is64Bit ? "64位(x64)" : "32位(x86)") + "DLL");
            System.err.println("[VoiceUtil] 请按以下步骤排查：");
            System.err.println("[VoiceUtil]   1. 确认JDK是" + (is64Bit ? "64" : "32") + "位版本");
            System.err.println("[VoiceUtil]   2. 将 " + dllFileName + " 复制到 JDK/bin 目录");
            System.err.println("[VoiceUtil]      或 启动时添加VM参数: -Djava.library.path=.");
            System.err.println("[VoiceUtil]   3. 检查Windows是否有SAPI语音引擎");
            System.err.println("[VoiceUtil] 语音播报功能将不可用，其他功能正常。");
            System.err.println("============================================================");
        }
    }

    // 延迟初始化：在语音线程上创建 voice 对象，避免 COM 跨线程序列化
    private static final AtomicReference<ActiveXComponent> voiceRef = new AtomicReference<>(null);

    // 专用于语音播报的单线程执行器
    private static final ExecutorService voiceExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "voice-speak-thread");
        t.setDaemon(true);
        return t;
    });

    /**
     * 异步朗读文字（不阻塞调用线程，窗口可立即开始办理业务）
     * 如果Jacob DLL未正确加载，静默跳过播报
     *
     * @param text 播报内容 例：请A001号到1窗口办理业务
     */
    public static void speak(String text) {
        if (!dllLoaded) {
            return; // DLL未加载，静默跳过
        }
        voiceExecutor.submit(() -> {
            try {
                ActiveXComponent v = voiceRef.get();
                if (v == null) {
                    // 在语音线程上创建 COM 对象，保证 STA 归属正确
                    v = new ActiveXComponent("Sapi.SpVoice");
                    voiceRef.set(v);
                }
                // SVSFlagsAsync = 1：异步播报，立即返回
                Dispatch.call(v, "Speak", new Variant(text), new Variant(1));
            } catch (Exception e) {
                LogUtil.error("语音播报失败：" + text, e);
            }
        });
    }

    /**
     * 设置语速 -10 ~ 10
     */
    public static void setRate(int rate) {
        voiceExecutor.submit(() -> {
            ActiveXComponent v = voiceRef.get();
            if (v != null) {
                Dispatch.put(v, "Rate", new Variant(rate));
            }
        });
    }

    /**
     * 设置音量 0 ~ 100
     */
    public static void setVolume(int volume) {
        voiceExecutor.submit(() -> {
            ActiveXComponent v = voiceRef.get();
            if (v != null) {
                Dispatch.put(v, "Volume", new Variant(volume));
            }
        });
    }

    /**
     * 关闭语音服务，释放COM资源
     */
    public static void shutdown() {
        voiceExecutor.submit(() -> {
            ActiveXComponent v = voiceRef.getAndSet(null);
            if (v != null) {
                try {
                    Dispatch.call(v, "Speak", new Variant(""), new Variant(2)); // 停止当前播报
                } catch (Exception ignored) {
                }
                v.safeRelease();
            }
        });
        voiceExecutor.shutdown();
    }
}
