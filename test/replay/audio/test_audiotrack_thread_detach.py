"""R348: a player thread that the audio code attached to the VM is detached when it ends, and only then."""
import unittest
from native_replay import extract, run_c, source

SECTION_START = 'static pthread_key_t s_detach_key;'
SECTION_END = 'static int audiotrack_init(void)'


class ThreadDetachTest(unittest.TestCase):
    def test_each_thread_attached_here_is_detached_at_its_end(self):
        text = source('audio_interface_audiotrack_java.c')
        section = text[text.index(SECTION_START):text.index(SECTION_END)]
        run_c(r'''
#include <assert.h>
#include <pthread.h>
#include <stddef.h>
#include <stdint.h>
typedef int32_t jint;
typedef const struct functions *JNIEnv;
struct functions { int unused; };
typedef const struct invoke *JavaVM;
struct invoke {
    jint (*GetEnv)(JavaVM *, void **, jint);
    jint (*AttachCurrentThread)(JavaVM *, JNIEnv **, void *);
    jint (*DetachCurrentThread)(JavaVM *);
};
#define JNI_OK 0
#define JNI_ERR (-1)
#define JNI_EDETACHED (-2)
#define JNI_VERSION_1_4 0x00010004
#define DBG2 if (0)
#define ERR if (0)
#define serprintf(...) do { } while (0)

static JNIEnv environment;
static __thread JNIEnv *here;
static int attached_now, attaches, detaches, refuse;

static jint get_env(JavaVM *vm, void **env, jint version) {
    (void)vm; (void)version;
    *env = here;
    return here ? JNI_OK : JNI_EDETACHED;
}
static jint attach(JavaVM *vm, JNIEnv **env, void *args) {
    (void)vm; (void)args;
    if (refuse) return JNI_ERR;
    here = *env = &environment;
    __atomic_add_fetch(&attached_now, 1, __ATOMIC_SEQ_CST);
    __atomic_add_fetch(&attaches, 1, __ATOMIC_SEQ_CST);
    return JNI_OK;
}
static jint detach(JavaVM *vm) {
    (void)vm;
    if (!here) return JNI_ERR;
    here = NULL;
    __atomic_sub_fetch(&attached_now, 1, __ATOMIC_SEQ_CST);
    __atomic_add_fetch(&detaches, 1, __ATOMIC_SEQ_CST);
    return JNI_OK;
}
static const struct invoke table = { get_env, attach, detach };
static JavaVM vm = &table;
static JavaVM *myVm = &vm;
typedef struct { JNIEnv *env; } audio_ctx_t;
''' + section + r'''
static void *plays(void *arg) {
    audio_ctx_t at = { NULL };
    (void)arg;
    for (int call = 0; call < 3; call++) {
        attach_thread(&at);
        assert(at.env == &environment);
    }
    return NULL;
}
static void *asks_three_times(void *arg) {
    int first = 5, second = 5;
    (void)arg;
    assert(attach_thread_current_vm(&first) == &environment && first == 1);
    assert(attach_thread_current_vm(&second) == &environment && second == 0);
    assert(attach_thread_current_vm(NULL) == &environment);
    return NULL;
}
static void *closes_early(void *arg) {
    (void)arg;
    assert(attach_thread_current_vm(NULL));
    assert((*myVm)->DetachCurrentThread(myVm) == JNI_OK);
    return NULL;
}
static void *is_javas_own(void *arg) {
    int attached = 5;
    (void)arg;
    here = &environment;
    assert(attach_thread_current_vm(&attached) == &environment && attached == 0);
    return here;
}
static void one(void *(*what)(void *)) {
    pthread_t thread;
    assert(!pthread_create(&thread, NULL, what, NULL));
    assert(!pthread_join(thread, NULL));
}
int main(void) {
    for (int film = 0; film < 50; film++)
        one(plays);
    assert(attached_now == 0);
    assert(attaches == 50 && detaches == 50);
    one(asks_three_times);
    assert(attaches == 51 && detaches == 51);
    one(closes_early);
    assert(attaches == 52 && detaches == 52 && attached_now == 0);
    one(is_javas_own);
    assert(attaches == 52 && detaches == 52);
    refuse = 1;
    int attached = 5;
    assert(attach_thread_current_vm(&attached) == NULL && attached == 0);
    return 0;
}
''')

    def test_no_audio_call_attaches_a_thread_past_the_helper(self):
        text = source('audio_interface_audiotrack_java.c')
        helper = extract(text, 'static JNIEnv * attach_thread_current_vm(')
        self.assertEqual(1, helper.count('->AttachCurrentThread('))
        self.assertEqual(1, text.count('->AttachCurrentThread('))


if __name__ == '__main__':
    unittest.main()
