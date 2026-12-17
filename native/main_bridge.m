#import "sts1_host.h"

#import <Foundation/Foundation.h>
#import <UIKit/UIKit.h>
#import <mach/mach.h>
#import <os/proc.h>

#include <dlfcn.h>
#include <errno.h>
#include <execinfo.h>
#include <fcntl.h>
#include <jni.h>
#include <pthread.h>
#include <signal.h>
#include <stdatomic.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>

static char g_docs_dir[1024] = {0};
static char g_mods_dir[1024] = {0};
static char g_bundle_dir[1024] = {0};
static char g_log_path[1024] = {0};
static char g_crash_path[1024] = {0};

static _Atomic int g_jvm_started = 0;
static _Atomic int g_jvm_running = 0;
static _Atomic int g_jvm_exit_code = 0;
static JavaVM *g_jvm = NULL;
static pthread_mutex_t g_log_lock = PTHREAD_MUTEX_INITIALIZER;
static FILE *g_log_fp = NULL;

// Keep reference so the linker retains all JNI symbols inside libOpenJDK & libgdx_ios_native
extern JNIEXPORT jint JNICALL JNI_OnLoad_java(JavaVM *vm, void *reserved);
extern JNIEXPORT jint JNICALL JNI_OnLoad_gdx(JavaVM *vm, void *reserved);
extern JNIEXPORT jint JNICALL JNI_OnLoad_gdx_freetype(JavaVM *vm, void *reserved);
extern JNIEXPORT jint JNICALL JNI_OnLoad_sts1ios(JavaVM *vm, void *reserved);
extern void sts1_register_all_gdx_natives(JNIEnv *env);

const char *sts1_documents_path(void) { return g_docs_dir; }
const char *sts1_mods_path(void) { return g_mods_dir; }
const char *sts1_bundle_path(void) { return g_bundle_dir; }

void sts1_bridge_log(const char *msg) {
    if (!msg) return;
    pthread_mutex_lock(&g_log_lock);
    if (g_log_fp) {
        fprintf(g_log_fp, "[sts1-ios] %s\n", msg);
        fflush(g_log_fp);
    } else {
        fprintf(stderr, "[sts1-ios] %s\n", msg);
    }
    pthread_mutex_unlock(&g_log_lock);
}

static void sts1_init_paths(void) {
    @autoreleasepool {
        NSString *docs = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, YES).firstObject ?: NSTemporaryDirectory();
        strlcpy(g_docs_dir, docs.fileSystemRepresentation, sizeof(g_docs_dir));
        snprintf(g_mods_dir, sizeof(g_mods_dir), "%s/mods", g_docs_dir);
        snprintf(g_log_path, sizeof(g_log_path), "%s/sts1-ios.log", g_docs_dir);
        snprintf(g_crash_path, sizeof(g_crash_path), "%s/sts1-crash.log", g_docs_dir);

        NSString *bundle = NSBundle.mainBundle.resourcePath ?: NSBundle.mainBundle.bundlePath;
        strlcpy(g_bundle_dir, bundle.fileSystemRepresentation, sizeof(g_bundle_dir));

        NSFileManager *fm = NSFileManager.defaultManager;
        for (NSString *sub in @[@"mods", @"mods/.sts1compat_cache", @"preferences", @"saves", @"runs", @"sts1_backups", @"Inbox"]) {
            [fm createDirectoryAtPath:[docs stringByAppendingPathComponent:sub]
          withIntermediateDirectories:YES attributes:nil error:nil];
        }
    }
}

static void crash_write_fd(int fd, const char *s) {
    if (fd < 0 || !s) return;
    size_t len = strlen(s);
    while (len > 0) {
        ssize_t w = write(fd, s, len);
        if (w <= 0) break;
        s += w;
        len -= (size_t)w;
    }
}

static void sts1_signal_handler(int sig, siginfo_t *info, void *uctx) {
    (void)uctx;
    const char *path = g_crash_path[0] ? g_crash_path : "/tmp/sts1-crash.log";
    int fd = open(path, O_WRONLY | O_CREAT | O_APPEND, 0644);
    if (fd >= 0) {
        char buf[256];
        snprintf(buf, sizeof(buf), "\n[StS1-iOS FATAL SIGNAL] sig=%d code=%d addr=%p\n",
                 sig, info ? info->si_code : 0, info ? info->si_addr : NULL);
        crash_write_fd(fd, buf);
        void *frames[48];
        int n = backtrace(frames, 48);
        if (n > 0) backtrace_symbols_fd(frames, n, fd);
        fsync(fd);
        close(fd);
    }
    signal(sig, SIG_DFL);
    raise(sig);
}

static void sts1_objc_exception_handler(NSException *ex) {
    const char *path = g_crash_path[0] ? g_crash_path : "/tmp/sts1-crash.log";
    int fd = open(path, O_WRONLY | O_CREAT | O_APPEND, 0644);
    if (fd >= 0) {
        NSString *msg = [NSString stringWithFormat:@"\n[StS1-iOS NSException] %@: %@\n%@\n",
                         ex.name, ex.reason, ex.callStackSymbols ?: @[]];
        crash_write_fd(fd, msg.UTF8String);
        fsync(fd);
        close(fd);
    }
}

static void sts1_install_crash_handlers(void) {
    NSSetUncaughtExceptionHandler(&sts1_objc_exception_handler);
    struct sigaction sa;
    memset(&sa, 0, sizeof(sa));
    sa.sa_sigaction = sts1_signal_handler;
    sa.sa_flags = SA_SIGINFO | SA_RESETHAND;
    sigemptyset(&sa.sa_mask);
    int sigs[] = { SIGABRT, SIGILL, SIGFPE, SIGBUS, SIGSEGV };
    for (size_t i = 0; i < sizeof(sigs) / sizeof(sigs[0]); i++) {
        sigaction(sigs[i], &sa, NULL);
    }
}

static NSInteger sts1_recommended_heap_mb(void) {
    unsigned long long phys = NSProcessInfo.processInfo.physicalMemory;
    unsigned long long mb = phys / (1024ULL * 1024ULL);
    if (mb >= 5600) return 1664;
    if (mb >= 3600) return 1280;
    return 960;
}

uint64_t sts1_native_footprint_bytes(void) {
    struct task_vm_info vm;
    mach_msg_type_number_t count = TASK_VM_INFO_COUNT;
    memset(&vm, 0, sizeof(vm));
    if (task_info(mach_task_self(), TASK_VM_INFO, (task_info_t)&vm, &count) == KERN_SUCCESS) {
        return (uint64_t)vm.phys_footprint;
    }
    return 0;
}

static void sts1_call_java_static_void(const char *clsName, const char *methodName) {
    if (!g_jvm) return;
    JNIEnv *env = NULL;
    jint attached = (*g_jvm)->GetEnv(g_jvm, (void **)&env, JNI_VERSION_1_8);
    int didAttach = 0;
    if (attached == JNI_EDETACHED) {
        if ((*g_jvm)->AttachCurrentThread(g_jvm, (void **)&env, NULL) != JNI_OK) return;
        didAttach = 1;
    } else if (attached != JNI_OK || !env) {
        return;
    }
    jclass cls = (*env)->FindClass(env, clsName);
    if (cls) {
        jmethodID mid = (*env)->GetStaticMethodID(env, cls, methodName, "()V");
        if (mid) (*env)->CallStaticVoidMethod(env, cls, mid);
        (*env)->DeleteLocalRef(env, cls);
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    if (didAttach) (*g_jvm)->DetachCurrentThread(g_jvm);
}

void sts1_notify_touch_config_changed(void) {
    sts1_call_java_static_void("io/sts1ios/gdx/GdxSdlNatives", "onTouchConfigChanged");
}

void sts1_notify_mod_control_changed(void) {
    sts1_call_java_static_void("io/sts1ios/gdx/GdxSdlNatives", "onModControlChanged");
}

void sts1_get_runtime_snapshot(char *out_json, int out_cap) {
    if (!out_json || out_cap <= 0) return;
    int fps = 0, fms = 0, th = 0, ctrl = 0;
    sts1_get_fps_snapshot(&fps, &fms, &th, &ctrl);
    uint64_t footMb = sts1_native_footprint_bytes() / (1024ULL * 1024ULL);
    uint64_t physMb = NSProcessInfo.processInfo.physicalMemory / (1024ULL * 1024ULL);
    snprintf(out_json, (size_t)out_cap,
             "{\"fps\":%d,\"frameMs\":%d,\"thermal\":%d,\"controller\":%d,"
             "\"footprintMb\":%llu,\"physicalMb\":%llu,\"effectiveCap\":%d,"
             "\"jvmRunning\":%d,\"heapCapMb\":%ld}",
             fps, fms, th, ctrl, footMb, physMb, sts1_get_effective_fps_limit(),
             atomic_load_explicit(&g_jvm_running, memory_order_acquire),
             (long)sts1_recommended_heap_mb());
}

static void *sts1_jvm_thread_entry(void *unused) {
    (void)unused;
    @autoreleasepool {
        // Retain explicit symbol refs so linker keeps JNI_OnLoad_* in main image
        volatile void *anchor1 = (void *)&JNI_OnLoad_java;
        volatile void *anchor2 = (void *)&JNI_OnLoad_gdx;
        volatile void *anchor3 = (void *)&JNI_OnLoad_sts1ios;
        volatile void *anchor4 = (void *)&JNI_OnLoad_gdx_freetype;
        (void)anchor1; (void)anchor2; (void)anchor3; (void)anchor4;

        NSString *bundle = [NSString stringWithUTF8String:g_bundle_dir];
        NSString *docs = [NSString stringWithUTF8String:g_docs_dir];
        NSString *runtimeHome = [bundle stringByAppendingPathComponent:@"runtime"];
        NSString *runtimePatch = [bundle stringByAppendingPathComponent:@"RuntimePatch.jar"];
        NSString *desktopJar = [bundle stringByAppendingPathComponent:@"desktop-1.0.jar"];
        NSString *bootJar = [bundle stringByAppendingPathComponent:@"sts1-boot.jar"];
        NSString *gdxJar = [bundle stringByAppendingPathComponent:@"gdx-ios-sdl2.jar"];
        NSString *mtsJar = [bundle stringByAppendingPathComponent:@"modthespire.jar"];
        NSString *compatJar = [bundle stringByAppendingPathComponent:@"sts1-runtime-compat.jar"];

        NSFileManager *fm = NSFileManager.defaultManager;
        if (![fm fileExistsAtPath:desktopJar]) {
            sts1_bridge_log("Missing desktop-1.0.jar in bundle");
            if (sts1_swift_show_fatal_error) {
                sts1_swift_show_fatal_error(
                    "缺少游戏本体 desktop-1.0.jar",
                    "当前安装包为开源壳包，请先在电脑运行 scripts/package_local_ipa.ps1 注入你本地正版《杀戮尖塔》的 desktop-1.0.jar 后再安装。"
                );
            }
            return NULL;
        }
        if (![fm fileExistsAtPath:runtimeHome] || ![fm fileExistsAtPath:bootJar]) {
            sts1_bridge_log("Missing OpenJDK runtime or sts1-boot.jar");
            if (sts1_swift_show_fatal_error) {
                sts1_swift_show_fatal_error("运行环境缺失", "安装包缺少 Java runtime 或启动引导器。");
            }
            return NULL;
        }

        if (sts1_swift_set_loading_progress) {
            sts1_swift_set_loading_progress(15, "正在初始化 OpenJDK Zero 运行时...");
        }

        setenv("JAVA_HOME", runtimeHome.fileSystemRepresentation, 1);
        chdir(docs.fileSystemRepresentation);

        // Do NOT put desktopJar on the system classpath; ModTheSpire's MTSClassLoader must load
        // desktop-1.0.jar child-first so @SpirePatch and AutoCompat patches take effect.
        NSMutableArray<NSString *> *cpParts = [NSMutableArray array];
        for (NSString *j in @[bootJar, gdxJar, mtsJar]) {
            if ([fm fileExistsAtPath:j]) [cpParts addObject:j];
        }
        NSString *classPath = [cpParts componentsJoinedByString:@":"];
        NSInteger heapMb = sts1_recommended_heap_mb();

        NSMutableArray<NSString *> *jvmArgs = [@[
            [@"-Djava.home=" stringByAppendingString:runtimeHome],
            [@"-Djava.class.path=" stringByAppendingString:classPath],
            [@"-Duser.dir=" stringByAppendingString:docs],
            [@"-Duser.home=" stringByAppendingString:docs],
            [@"-Djava.io.tmpdir=" stringByAppendingString:NSTemporaryDirectory()],
            @"-Djava.awt.headless=true",
            @"-Dfile.encoding=UTF-8",
            @"-Xint",
            [NSString stringWithFormat:@"-Xmx%ldm", (long)heapMb],
            @"-XX:CompressedClassSpaceSize=128m",
            [@"-Dsts1.ios.bundle=" stringByAppendingString:bundle],
            [@"-Dsts1.ios.documents=" stringByAppendingString:docs],
            [@"-Dsts1.ios.mods=" stringByAppendingString:[docs stringByAppendingPathComponent:@"mods"]],
            [@"-Dsts1.ios.compat_mod=" stringByAppendingString:compatJar],
            [@"-Dsts1.ios.desktop_jar=" stringByAppendingString:desktopJar],
            [@"-Dsts1.ios.mts_jar=" stringByAppendingString:mtsJar],
            @"-Djava.system.class.loader=io.sts1ios.boot.StS1SystemClassLoader",
            @"--enable-native-access=ALL-UNNAMED",
            @"--sun-misc-unsafe-memory-access=allow",
            @"-Dsun.misc.unsafe.memory.access=allow",
            @"--add-opens=java.base/java.lang=ALL-UNNAMED",
            @"--add-opens=java.base/java.lang.reflect=ALL-UNNAMED",
            @"--add-opens=java.base/java.util=ALL-UNNAMED",
            @"--add-opens=java.base/java.io=ALL-UNNAMED",
            @"--add-opens=java.base/java.net=ALL-UNNAMED",
            @"--add-opens=java.base/java.nio=ALL-UNNAMED",
            @"--add-opens=java.base/sun.nio.ch=ALL-UNNAMED",
            @"--add-opens=jdk.unsupported/sun.misc=ALL-UNNAMED",
            @"--add-opens=java.base/jdk.internal.loader=ALL-UNNAMED",
            @"--add-opens=java.base/jdk.internal.reflect=ALL-UNNAMED",
            @"--add-exports=java.base/jdk.internal.reflect=ALL-UNNAMED",
            @"--add-opens=java.base/jdk.internal.misc=ALL-UNNAMED",
            @"--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED"
        ] mutableCopy];

        if ([fm fileExistsAtPath:runtimePatch]) {
            [jvmArgs addObject:[@"--patch-module=java.base=" stringByAppendingString:runtimePatch]];
        }

        JavaVMOption *options = (JavaVMOption *)calloc(jvmArgs.count, sizeof(JavaVMOption));
        for (NSUInteger i = 0; i < jvmArgs.count; i++) {
            options[i].optionString = strdup(jvmArgs[i].UTF8String);
        }

        JavaVMInitArgs vmArgs = {0};
        vmArgs.version = JNI_VERSION_1_8;
        vmArgs.nOptions = (jint)jvmArgs.count;
        vmArgs.options = options;
        vmArgs.ignoreUnrecognized = JNI_TRUE;

        sts1_bridge_log([[NSString stringWithFormat:@"Creating JavaVM (-Xint -Xmx%ldm)...", (long)heapMb] UTF8String]);
        JNIEnv *env = NULL;
        jint rc = JNI_CreateJavaVM(&g_jvm, (void **)&env, &vmArgs);
        for (NSUInteger i = 0; i < jvmArgs.count; i++) free(options[i].optionString);
        free(options);

        if (rc != JNI_OK || !env || !g_jvm) {
            char err[128];
            snprintf(err, sizeof(err), "JNI_CreateJavaVM 失败 (错误码 %d)", (int)rc);
            sts1_bridge_log(err);
            if (sts1_swift_show_fatal_error) sts1_swift_show_fatal_error("JVM 初始化失败", err);
            return NULL;
        }

        atomic_store_explicit(&g_jvm_running, 1, memory_order_release);
        // Promote current image to RTLD_GLOBAL when hosted inside LiveContainer so dlsym(RTLD_DEFAULT) sees symbols,
        // and explicitly bind all 322 LibGDX / OpenAL / iOS host JNI methods via RegisterNatives.
        Dl_info dli;
        if (dladdr((const void *)&JNI_OnLoad_sts1ios, &dli) && dli.dli_fname) {
            dlopen(dli.dli_fname, RTLD_NOW | RTLD_GLOBAL);
        }
        sts1_register_all_gdx_natives(env);
        if (sts1_swift_set_loading_progress) {
            sts1_swift_set_loading_progress(30, "JVM 就绪，正在加载 ModTheSpire 与兼容层...");
        }

        jclass bootCls = (*env)->FindClass(env, "io/sts1ios/boot/StS1BootMain");
        if (!bootCls) {
            if ((*env)->ExceptionCheck(env)) { (*env)->ExceptionDescribe(env); (*env)->ExceptionClear(env); }
            sts1_bridge_log("Cannot find io.sts1ios.boot.StS1BootMain");
            if (sts1_swift_show_fatal_error) sts1_swift_show_fatal_error("引导类缺失", "找不到 StS1BootMain");
            atomic_store_explicit(&g_jvm_running, 0, memory_order_release);
            return NULL;
        }

        jmethodID mainMid = (*env)->GetStaticMethodID(env, bootCls, "main", "([Ljava/lang/String;)V");
        jclass strCls = (*env)->FindClass(env, "java/lang/String");
        jobjectArray jargs = (*env)->NewObjectArray(env, 0, strCls, NULL);
        sts1_bridge_log("Invoking StS1BootMain.main...");
        (*env)->CallStaticVoidMethod(env, bootCls, mainMid, jargs);

        if ((*env)->ExceptionCheck(env)) {
            jthrowable exc = (*env)->ExceptionOccurred(env);
            (*env)->ExceptionDescribe(env);
            (*env)->ExceptionClear(env);
            NSString *detail = @"请点击「查看运行日志」或查看 Documents/sts1-ios.log 获取详细堆栈。";
            if (exc) {
                NSMutableString *chain = [NSMutableString string];
                jclass objCls = (*env)->FindClass(env, "java/lang/Object");
                jclass thrCls = (*env)->FindClass(env, "java/lang/Throwable");
                jmethodID toStr = objCls ? (*env)->GetMethodID(env, objCls, "toString", "()Ljava/lang/String;") : NULL;
                jmethodID getCause = thrCls ? (*env)->GetMethodID(env, thrCls, "getCause", "()Ljava/lang/Throwable;") : NULL;
                jthrowable cur = (jthrowable)(*env)->NewLocalRef(env, exc);
                int depth = 0;
                while (cur && depth < 5) {
                    if (toStr) {
                        jstring js = (jstring)(*env)->CallObjectMethod(env, cur, toStr);
                        if ((*env)->ExceptionCheck(env)) { (*env)->ExceptionClear(env); js = NULL; }
                        if (js) {
                            const char *utf = (*env)->GetStringUTFChars(env, js, NULL);
                            if (utf) {
                                if (depth > 0) [chain appendString:@"\nCaused by: "];
                                [chain appendFormat:@"%s", utf];
                                (*env)->ReleaseStringUTFChars(env, js, utf);
                            }
                            (*env)->DeleteLocalRef(env, js);
                        }
                    }
                    jthrowable next = getCause ? (jthrowable)(*env)->CallObjectMethod(env, cur, getCause) : NULL;
                    if ((*env)->ExceptionCheck(env)) { (*env)->ExceptionClear(env); next = NULL; }
                    (*env)->DeleteLocalRef(env, cur);
                    cur = next;
                    depth++;
                }
                if (cur) (*env)->DeleteLocalRef(env, cur);
                if (objCls) (*env)->DeleteLocalRef(env, objCls);
                if (thrCls) (*env)->DeleteLocalRef(env, thrCls);
                if (chain.length > 0) {
                    detail = [NSString stringWithFormat:@"%@\n\n请查看「运行日志」获取完整堆栈。", chain];
                }
                (*env)->DeleteLocalRef(env, exc);
            }
            atomic_store_explicit(&g_jvm_exit_code, 1, memory_order_release);
            if (sts1_swift_show_fatal_error) {
                sts1_swift_show_fatal_error("游戏运行异常退出", detail.UTF8String);
            }
        }
        atomic_store_explicit(&g_jvm_running, 0, memory_order_release);
        (*g_jvm)->DetachCurrentThread(g_jvm);
    }
    return NULL;
}

void sts1_start_jvm_thread_if_needed(void) {
    if (atomic_exchange_explicit(&g_jvm_started, 1, memory_order_acq_rel) != 0) {
        return;
    }
    pthread_attr_t attr;
    pthread_attr_init(&attr);
    pthread_attr_setstacksize(&attr, 8 * 1024 * 1024);
    pthread_attr_setdetachstate(&attr, PTHREAD_CREATE_DETACHED);
    pthread_t tid;
    pthread_create(&tid, &attr, sts1_jvm_thread_entry, NULL);
    pthread_attr_destroy(&attr);
}

int main(int argc, char *argv[]) {
    @autoreleasepool {
        sts1_init_paths();
        g_log_fp = fopen(g_log_path, "w");
        if (g_log_fp) {
            dup2(fileno(g_log_fp), STDOUT_FILENO);
            dup2(fileno(g_log_fp), STDERR_FILENO);
            setvbuf(stdout, NULL, _IOLBF, 0);
            setvbuf(stderr, NULL, _IOLBF, 0);
        }
        sts1_install_crash_handlers();
        sts1_bridge_log("Launching SlayTheSpire-iOS host...");
        return UIApplicationMain(argc, argv, nil, @"StS1AppDelegate");
    }
}
