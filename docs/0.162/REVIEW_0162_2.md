# Review notes: the owner's walkthrough of 0.162.2

Each finding is an issue (milestone 0.163); the builder fixes them ahead of features. The owner's words and the
decision here, the detail in the issue.

- **R449 (#378), Settings descriptions too dim** (1 Jan 2027, screenshot of Settings › Audio): "the description under
  each setting on the settings page and the text colour, I don't feel it's readable enough". Measured: unfocused second
  lines about `#979FAD` (rule `#C9D3E6`); on the focused box the second line about `#5C5E63` and the value about
  `#484A4F` (rule `#0B0D12`). Proposed: bring both to the rule. Waiting for the builder.
