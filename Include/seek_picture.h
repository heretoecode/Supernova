#ifndef SUPERNOVA_SEEK_PICTURE_H
#define SUPERNOVA_SEEK_PICTURE_H
#include <stdint.h>

/* A token belongs to one requested seek. Only its bound output epoch may end it. */
typedef struct seek_picture_gate {
    uint64_t ticket __attribute__((aligned(8)));
} SEEK_PICTURE_GATE;

static inline void seek_picture_arm(SEEK_PICTURE_GATE *gate, uint32_t token)
{
    __atomic_store_n(&gate->ticket, token ? ((uint64_t)token << 32) | UINT32_MAX : 0, __ATOMIC_RELEASE);
}

static inline void seek_picture_bind(SEEK_PICTURE_GATE *gate, uint32_t epoch)
{
    uint64_t old = __atomic_load_n(&gate->ticket, __ATOMIC_ACQUIRE);
    if (old && (uint32_t)old == UINT32_MAX) {
        uint64_t bound = (old & UINT64_C(0xffffffff00000000)) | epoch;
        __atomic_compare_exchange_n(&gate->ticket, &old, bound, 0, __ATOMIC_ACQ_REL, __ATOMIC_ACQUIRE);
    }
}

static inline uint32_t seek_picture_take(SEEK_PICTURE_GATE *gate, uint32_t epoch)
{
    uint64_t old = __atomic_load_n(&gate->ticket, __ATOMIC_ACQUIRE);
    if (!old || (uint32_t)old == UINT32_MAX || (uint32_t)old != epoch)
        return 0;
    return __atomic_compare_exchange_n(&gate->ticket, &old, 0, 0, __ATOMIC_ACQ_REL, __ATOMIC_ACQUIRE)
        ? (uint32_t)(old >> 32) : 0;
}
#endif
