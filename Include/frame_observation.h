#ifndef FRAME_OBSERVATION_H
#define FRAME_OBSERVATION_H
#include <stdint.h>
#include <stddef.h>

typedef uint64_t FRAME_COUNTER __attribute__((aligned(8)));
typedef int64_t FRAME_PHASE __attribute__((aligned(8)));

/* These are output submissions and internal drops, never compositor presentation timestamps. */
typedef struct {
    FRAME_COUNTER accepted;
    FRAME_COUNTER late;
    FRAME_COUNTER stale;
    FRAME_COUNTER early;
    FRAME_COUNTER last_submit_ns;
    FRAME_PHASE scheduled_phase_ms;
    uint32_t coverage, decoder_revision;
    char decoder[128];
} FRAME_OBSERVATION;

static inline void frame_observation_increment(FRAME_COUNTER *counter)
{
    __atomic_add_fetch(counter, 1, __ATOMIC_RELAXED);
}

static inline void frame_observation_decoder(FRAME_OBSERVATION *value, const char *name)
{
    __atomic_add_fetch(&value->decoder_revision, 1, __ATOMIC_ACQ_REL);
    size_t i = 0;
    for (; i < sizeof(value->decoder) - 1 && name && name[i]; i++)
        __atomic_store_n(&value->decoder[i], name[i], __ATOMIC_RELAXED);
    __atomic_store_n(&value->decoder[i], 0, __ATOMIC_RELAXED);
    __atomic_add_fetch(&value->decoder_revision, 1, __ATOMIC_RELEASE);
}

static inline void frame_observation_name(FRAME_OBSERVATION *value, char *name, size_t capacity)
{
    if (!capacity) return;
    name[0] = 0;
    /* Bounded snapshot: a concurrent decoder replacement yields unknown, never a partial invented name. */
    uint32_t before = __atomic_load_n(&value->decoder_revision, __ATOMIC_ACQUIRE);
    if (before & 1) return;
    size_t i = 0;
    for (; i < capacity - 1 && i < sizeof(value->decoder); i++) {
        name[i] = __atomic_load_n(&value->decoder[i], __ATOMIC_RELAXED);
        if (!name[i]) break;
    }
    name[i < capacity ? i : capacity - 1] = 0;
    if (before != __atomic_load_n(&value->decoder_revision, __ATOMIC_ACQUIRE)) name[0] = 0;
}
#endif
