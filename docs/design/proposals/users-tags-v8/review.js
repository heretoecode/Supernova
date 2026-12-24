// Review copies for the owner (23 Dec 2026). Approved before; in drawing order, renumbered 01–30.
module.exports = {
  '01-user-switcher': { file: '01 Who\'s watching - the switcher - review', title: '01 Who\'s watching (top bar)', notes: [
      { find: 'Default user on this device', note: 'The person icon at the left of the top bar opens this.' },
      { find: 'Alex and Me', note: 'A group: watch together, progress counts for both.' },
      { find: 'Watches anything; changes nothing', note: 'Guest, for visitors.' },
      { find: 'Edit users and tags', note: 'Opens picture 02.' }] },
  '02-edit-users-and-tags': { file: '02 Edit users and tags - review', title: '02 Edit users and tags', notes: [
      { find: 'Add a user', note: 'Users, with how many titles each has.' },
      { find: '24 titles · on Home in season', note: 'Tags below, with their size and Home setting.' }] },
  '03-edit-a-user': { file: '03 Edit a user - review', title: '03 Edit a user', notes: [
      { find: 'Name', box: [1180, 300, 680, 64], note: 'Name and icon.' },
      { find: 'tracking off until turned on', note: 'Their own Trakt account, if they want one.' },
      { find: 'Delete Alex', note: 'Delete (picture 05).' }] },
  '03g-edit-guest': { file: '04 Edit Guest - clear guest - review', title: '04 Guest', notes: [
      { find: 'Clear guest', note: 'Clear guest: resets their progress and watchlist.' },
      { find: 'Guest cleared', up: 120, note: 'Notice with Undo.' }] },
  '04-delete-a-user': { file: '05 Delete a user - review', title: '05 Delete a user', notes: [
      { find: 'No videos are deleted.', note: 'Says what goes and that no videos are deleted.' },
      { find: 'Move to Together', note: 'Where their titles go.' },
      { find: 'Garden Shows', note: 'Keep or delete the tags they made.' }] },
  '05-long-press-tags': { file: '06 Long press - Tags in the menu - review', title: '06 Long press on a title', notes: [
      { find: 'Me · Classics', note: 'Tags row in the menu: whose it is, and its tags.' }] },
  '06-tags-list': { file: '07 Choosing users and tags - review', title: '07 Choosing users and tags', notes: [
      { find: 'Together', box: [976, 222, 540, 190], note: 'Tick its users…' },
      { find: 'Classics', up: 60, note: '…and tags.' },
      { find: 'New tag', note: 'New tag opens the keyboard (picture 08).' }] },
  '07-new-tag': { file: '08 New tag - keyboard - review', title: '08 New tag', notes: [
      { find: 'Garden Shows', note: 'Typed with the one shared keyboard.' }] },
  '08-details-hero-tags': { file: '09 Details - tags on the hero - review', title: '09 Details: tags on the hero', notes: [
      { find: 'Together', up: 60, note: 'Whose it is and its tags, as small chips.' }] },
  '09-filters': { file: '10 Filters - users and tags - review', title: '10 Filters', notes: [
      { find: 'Users', up: 60, note: 'Show or hide other people\'s titles.' },
      { find: 'Christmas', up: 60, note: 'Filter by tag.' },
      { find: 'hides Alex and Together', note: 'Says what\'s hidden in this view.' }] },
  '10-library-care-tags': { file: '11 Library Care - tags - review', title: '11 Library Care: tags', notes: [
      { find: 'New titles without a user', note: 'New titles with no user, to tag.' },
      { find: 'Titles that look like a tag you use', note: 'Suggested tags (pictures 17–19).' }] },
  '11-select-mode': { file: '12 Select mode - review', title: '12 Select mode', notes: [
      { find: 'Tag 3 titles', note: 'Tick several titles and tag them in one go.' },
      { find: 'Select mode · 3 of 8 ticked', note: 'How many are ticked.' }] },
  '12-search-hidden-title': { file: '13 Search finds hidden titles - review', title: '13 Search', notes: [
      { find: 'hidden from Me', note: 'Search still finds titles hidden from your view, and says why.' }] },
  '13-guest-notice': { file: '14 Watching as Guest - review', title: '14 Watching as Guest', notes: [
      { find: 'You\'re watching as Guest', up: 120, note: 'Files and Settings are closed to Guest.' }] },
  '14-watch-without-alex': { file: '15 Watch without Alex - review', title: '15 Watch without Alex?', notes: [
      { find: 'Watch without Alex?', up: 160, note: 'Starting a group\'s show alone asks first.' },
      { find: 'We\'re both here', note: 'Wait, watch now, or say you\'re together.' }] },
  '15-edit-a-tag': { file: '16 Edit a tag - review', title: '16 Edit a tag', notes: [
      { find: 'Show as a row', note: 'Show a tag as a Home row: always, never or in season.' },
      { find: '1 Dec', note: 'Its season.' },
      { find: 'Delete Christmas', note: 'Delete: comes off its titles; no videos deleted.' }] },
  '16-suggested-tags': { file: '17 Suggested tags - review', title: '17 Suggested tags', notes: [
      { find: 'in its TMDB keywords', up: 40, note: 'Each suggestion says why.' },
      { find: 'Add Christmas', up: 50, note: 'One press to add, or Skip.' }] },
  '16b-suggest-a-new-tag': { file: '18 Suggesting a new tag - review', title: '18 A new tag suggested', notes: [
      { find: 'Ghibli', up: 60, note: 'It can suggest a new tag when several titles share something.' },
      { find: 'Make tag', up: 50, note: 'Make tag, or Skip.' }] },
  '16c-new-tag-made': { file: '19 New tag made - review', title: '19 New tag made', notes: [
      { find: 'Ghibli made', up: 120, note: 'Notice with Undo.' }] },
  '17-icon-picker': { file: '20 Icon picker - review', title: '20 Icons', notes: [
      { find: 'People', up: 60, note: 'Icons in three groups: people…' },
      { find: 'Occasions', up: 60, note: '…occasions…' },
      { find: 'Genres', up: 60, note: '…and genres.' }] },
  '18-onboarding-whos-watching': { file: '21 Onboarding - who\'s watching - review', title: '21 Onboarding: who\'s watching', notes: [
      { find: 'Step 3 of 4 · optional', note: 'An optional step in the first start.' },
      { find: 'Add a person', note: 'Add people, and Guest.' },
      { find: 'Skip this step', note: 'Skip if it\'s just you.' }] },
  '19-automatic-tagging': { file: '22 Automatic tagging - review', title: '22 Automatic tagging', notes: [
      { find: 'New videos in these folders become Alex', note: 'Folders whose new videos become this person\'s.' }] },
  '20-folders-list': { file: '23 A user\'s folders - review', title: '23 A user\'s folders', notes: [
      { find: 'No folders yet.', note: 'None yet.' },
      { find: 'Opens the folder picker', note: 'Add a folder.' }] },
  '21-choose-a-folder': { file: '24 Choose a folder - review', title: '24 Choose a folder', notes: [
      { find: 'Choose a folder for Alex', note: 'The usual folder picker.' },
      { find: 'Use this folder', note: 'Use this folder, or open it.' }] },
  '22-folder-added': { file: '25 Folder added - review', title: '25 Folder added', notes: [
      { find: 'Media Drive › TV Shows · 18 videos', note: 'The folder, with Remove.' },
      { find: 'Garden Wars added', up: 120, note: 'Its videos are now theirs; notice with Undo.' }] },
  '23-users-and-groups': { file: '26 Users and groups - review', title: '26 Users and groups', notes: [
      { find: 'Groups', up: 60, note: 'Groups listed apart from users.' },
      { find: 'Add a group', note: 'Add a group: two or more people.' }] },
  '24-edit-a-group-members': { file: '27 Edit a group - members - review', title: '27 Edit a group', notes: [
      { find: 'watched here counts for each member', note: 'Watching as the group counts for each member.' },
      { find: 'A group needs at least two people.', note: 'Tick members; Guest can\'t join.' }] },
  '25-add-a-user-also-in': { file: '28 Add a user - also in - review', title: '28 Add a user: groups', notes: [
      { find: 'Groups Sam watches with', note: 'Which groups the new person joins.' },
      { find: 'New group with Sam', note: 'Or start a new group.' }] },
  '26-add-suggested-tags': { file: '29 Add suggested tags to selected titles - review', title: '29 Add suggested tags (Select mode)', notes: [
      { find: 'Add suggested tags', box: [392, 228, 1040, 80], note: 'Tags many titles from suggestions.' },
      { find: 'The strongest suggestions only', note: 'How many per title.' },
      { find: 'Adds 19 tags across 12 titles', note: 'Shows what it will add before you apply.' }] },
  '27-suggested-tags-all': { file: '30 Suggested tags for every title - review', title: '30 Suggested tags: every title', notes: [
      { find: 'Add top suggestions for every title', note: 'Do the whole library at once; Undo afterwards.' }] }
};
