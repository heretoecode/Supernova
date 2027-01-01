# Review notes: the owner's walkthrough of 0.162.2

Each finding is an issue (milestone 0.163); the builder fixes them ahead of features. The owner's words and the
decision here, the detail in the issue.

- **R449 (#378), Settings descriptions too dim** (1 Jan 2027, screenshot of Settings › Audio): "the description under
  each setting on the settings page and the text colour, I don't feel it's readable enough". Measured: unfocused second
  lines about `#979FAD` (rule `#C9D3E6`); on the focused box the second line about `#5C5E63` and the value about
  `#484A4F` (rule `#0B0D12`). Proposed: bring both to the rule. Waiting for the builder.

## Diagnostics report, 1 Jan 2027 (16:34, 0.162.2)

The owner watched a film on 31 Dec (on 0.162.1): about 1 h 53 min over SFTP 1, finished, 0 frames dropped, picture
and sound in step, one 2-minute pause reconnected in 2 s, the end-credits skip used. No crashes on 0.162.x.

What the owner did not see:
- **R484 (#413):** Back from the player froze the screen for 1 s (the engine shut down on the main thread). Fix: release it
  on a background thread.
- **R485 (#414):** the report counts only the 1-minute play on 0.162.2 and leaves out the film; it misreads one reconnect
  as 18 minutes, and calls the owner's own pause a stall. Fix: count by the report's period, measure recovery to the
  first frame.
- **#334 (still open):** Settings lags behind the remote (slowest 677 ms, 23 % of presses over 100 ms) and its frames
  are 4.5 % slow. Evidence added to the issue.
- Watch, no issue: the first library read after a start took about 18 s in the background (query 5.9 s, rows 12.4 s);
  36 artwork misses where TMDB had no picture; Android ends Supernova's helper processes in the background (normal).
