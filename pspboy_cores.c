diff --git a/tmp/pspboy-review/native/pspboy_cores.c b/tmp/pspboy-review/native/pspboy_cores.c
index 0000000..0000000 100644
--- a/tmp/pspboy-review/native/pspboy_cores.c
+++ b/tmp/pspboy-review/native/pspboy_cores.c
@@ -136,12 +136,17 @@
     cmd &= 0xffff; /* strip RETRO_ENVIRONMENT_EXPERIMENTAL */
     switch (cmd) {
     case 1: g_rotation = data ? *(const unsigned *)data : 0; return true;
-    case 3: *(bool *)data = true; return true;
-    case 6: if (data) logmsg(4, "msg: %s", ((struct message *)data)->msg); return true;
+    case 3: if (!data) return false; *(bool *)data = true; return true;
+    case 6: {
+        const struct message *m = (const struct message *)data;
+        if (m && m->msg) logmsg(4, "msg: %s", m->msg);
+        return true;
+    }
     case 7: atomic_store_explicit(&g_shutdown, 1, memory_order_relaxed); return true;
     case 8: return true;
-    case 9: *(const char **)data = g_sys_dir; return true;
+    case 9: if (!data) return false; *(const char **)data = g_sys_dir; return true;
     case 10: {
+        if (!data) return false;
         unsigned f = *(const unsigned *)data;
         if (f > 2) return false;
         g_pixfmt = f;
@@ -150,6 +155,7 @@
     case 11: return true;
     case 15: {
         struct variable *v = (struct variable *)data;
+        if (!v || !v->key) return false;
         for (int i = 0; i < opt_n; i++)
             if (strcmp(opt_k[i], v->key) == 0) { v->value = opt_v[i]; return true; }
         v->value = NULL;
@@ -156,23 +162,23 @@
         return false;
     }
     case 16: case 53: case 54: case 67: case 68: return true;
-    case 17: *(bool *)data = opt_dirty ? true : false; opt_dirty = 0; return true;
+    case 17: if (!data) return false; *(bool *)data = opt_dirty ? true : false; opt_dirty = 0; return true;
     case 18: return true;
-    case 24: *(uint64_t *)data = (1u << 1) | (1u << 5); return true;
-    case 27: ((struct log_cb *)data)->log = core_log; return true;
-    case 30: *(const char **)data = g_sys_dir; return true;
-    case 31: *(const char **)data = g_save_dir; return true;
-    case 32: g_av = *(const struct av_info *)data; return true;
+    case 24: if (!data) return false; *(uint64_t *)data = (1u << 1) | (1u << 5); return true;
+    case 27: if (!data) return false; ((struct log_cb *)data)->log = core_log; return true;
+    case 30: if (!data) return false; *(const char **)data = g_sys_dir; return true;
+    case 31: if (!data) return false; *(const char **)data = g_save_dir; return true;
+    case 32: if (!data) return false; g_av = *(const struct av_info *)data; return true;
     case 35: case 36: case 44: return true;
-    case 37: g_av.geo = *(const struct geometry *)data; return true;
-    case 38: *(const char **)data = "PSPBoy"; return true;
-    case 39: *(unsigned *)data = 0; return true;
-    case 47: *(int *)data = 3; return true;
-    case 49: *(bool *)data = false; return true;
+    case 37: if (!data) return false; g_av.geo = *(const struct geometry *)data; return true;
+    case 38: if (!data) return false; *(const char **)data = "PSPBoy"; return true;
+    case 39: if (!data) return false; *(unsigned *)data = 0; return true;
+    case 47: if (!data) return false; *(int *)data = 3; return true;
+    case 49: if (!data) return false; *(bool *)data = false; return true;
     case 51: return true;
-    case 52: *(unsigned *)data = 0; return true;
-    case 59: *(unsigned *)data = 0; return true;
-    case 61: *(unsigned *)data = 1; return true;
+    case 52: if (!data) return false; *(unsigned *)data = 0; return true;
+    case 59: if (!data) return false; *(unsigned *)data = 0; return true;
+    case 61: if (!data) return false; *(unsigned *)data = 1; return true;
     default: return false; /* includes SET_HW_RENDER: software rendering only */
     }
 }
@@ -239,6 +245,7 @@
 }
 
 static size_t audio_batch_cb(const int16_t *d, size_t frames) {
+    if (frames > SIZE_MAX / 2u) return 0;
     ring_push(d, frames * 2);
     return frames;
 }
