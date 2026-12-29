# 0.162.1: judgement calls

Things decided without asking, each with its reason, so they can be changed later.

- **#314, a scan slows a running copy instead of stopping it.** The issue allowed one pause per scan or none. None is
  simpler, and scans still come first: the copy keeps to a quarter of the time and 2 MB/s.
- **#314, network copies kept by 0.161.2 are offered, not removed by themselves.** 0.161.2 didn't write down why each was
  kept, so Transfers asks once (Remove them · Keep them). From 0.162.1 on the reason is kept, and they go by themselves.
