# 0.160.4: judgement calls

Made without stopping for questions. Each can be changed.

1. **Connections and drives go by number** ("SMB 1", "WebDAV 2", "Drive 1"), never by name or address. Each keeps its
   number from one report to the next, so they can be compared.
2. **Android closing the app in the background to free memory is listed but not a finding.** That is Android's
   housekeeping; a crash, no answer, or running out of memory on screen is a finding.
3. **"Since last time" mentions a change of 15% or more;** smaller ones are noise. Freezes and focus slips are
   compared per ten hours of use, so a longer week doesn't look worse.
4. **A connection is called slow under 12 MB/s,** and only once enough was read to tell: about what the heaviest 4K
   films need.
5. **Sound and picture are "apart" beyond 80 ms,** about where people begin to notice.
6. **A drive's reads are added up and written once a minute,** as a scan opens thousands of small files. A read that
   fails is written at once. The app only listens to what it reads anyway: no speed test, and nothing is written.
7. **The first report from this version has nothing to compare with,** and says so; the next one compares.
8. **The emulator's limits:** a crash always fails that check. Slowness fails it only once a green run has shown what
   an emulator without a graphics chip can manage. It never holds up a build for the Shield.
