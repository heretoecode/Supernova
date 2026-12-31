// Review copies for the owner (31 Dec 2026): every new piece numbered and explained under the picture.
module.exports = {
  '01-space-saver': { file: '01 Space saver - Library Care', title: '01 Space saver (Files › Library Care)',
    intro: 'Needs Sonarr and Radarr connected (picture 06). Figures here are made up.', notes: [
      { find: 'Space on the Seedbox', up: 40, note: 'How full the server is, as Radarr and Sonarr report it.' },
      { find: 'Watched titles take', note: 'The amber mark shows how much of that is things you have already watched.' },
      { find: 'Watched, Still Taking Space', up: 40, note: 'Everything watched, biggest first; part-watched shows say which seasons.' },
      { find: 'Remove', up: 40, note: 'Remove deletes it on the server and tells Radarr or Sonarr not to fetch it again (Undo notice as usual).' },
      { find: 'Keep', up: 40, note: 'Keep takes it off this list for good.' }] },
  '02-film-ends-rate-and-space': { file: '02 When a film ends - rate it and Space saver', title: '02 When a film ends',
    intro: 'A card as the credits start (where Up Next sits for an episode). Two ideas in one card; either can be switched off.', notes: [
      { find: 'How was it?', up: 40, note: 'Rate it when it ends: 1 to 10, sent to Trakt, which improves its picks and Because you watched.' },
      { find: 'Left and Right', note: 'Back skips the rating; nothing is sent.' },
      { find: 'Done with it?', up: 40, note: 'Space saver\'s offer: remove the film now and tell Radarr not to fetch it again.' },
      { find: 'Ask in a week', up: 40, note: 'Or keep it, or be asked again in a week.' }] },
  '03-night-mode-clearer-dialogue': { file: '03 Player - Night mode and Clearer dialogue', title: '03 Night mode and clearer dialogue',
    intro: 'In the player\'s Sound panel.', notes: [
      { find: 'Night mode', up: 40, note: 'Evens out the sound: bangs quieter, whispers louder.' },
      { find: 'Clearer dialogue', up: 40, note: 'Lifts voices above music and effects: Off, Low, Medium, High.' },
      { find: 'Night mode on its own', up: 40, note: 'Switches Night mode on by itself after a set time.' },
      { find: 'untouched to an amplifier', note: 'Only works on sound the Shield decodes; with passthrough to an amplifier the row says to use the amplifier\'s own setting.' }] },
  '04-content-warnings': { file: '04 Content warnings as a film starts', title: '04 Content warnings',
    intro: 'Shown top left for about six seconds as a film starts, then gone. A switch in Settings › Playback turns it off.', notes: [
      { find: 'Strong language', up: 50, note: 'The age rating and what it is for.' },
      { find: 'Rated by the BBFC', note: 'Where it comes from. Honest caveat: TMDB\'s rating details are often empty, so many films would show only the age.' }] },
  '05-remove-tell-radarr': { file: '05 Removing a title - tell Radarr too', title: '05 Deleting through Radarr and Sonarr',
    intro: 'The remove question gains two rows when Radarr or Sonarr is connected.', notes: [
      { find: 'Tell Radarr to stop looking for it', up: 40, note: 'So a deleted title isn\'t fetched again; on by default (Sonarr for shows).' },
      { find: 'Take it off my Trakt watchlist too', note: 'Optional, off by default.' }] },
  '06-settings-services-arr-jellyfin': { file: '06 Settings - Services - Sonarr, Radarr, Jellyfin', title: '06 Settings › Services',
    intro: 'Two new groups. Seerr\'s groups (already drawn in Discover and request) sit above these.', notes: [
      { find: 'Sonarr', up: 40, note: 'Each connects with its address and key (typed on the one keyboard, never shown, never in backups or reports).' },
      { find: 'When I remove a title', up: 40, note: 'What they are told on a delete: Stop looking for it, Nothing, or Ask.' },
      { find: 'Space Saver', up: 40, note: 'When to offer removing watched titles: At the end, In Library Care only, or Off.' },
      { find: 'Remove watched titles by themselves', up: 40, note: 'Optional clear-out after 7, 30 or 90 days, only once every user has finished it. Never by default.' },
      { find: 'Share watched with Jellyfin', up: 40, note: 'Watched ticks shared both ways with Jellyfin.' },
      { find: 'Jellyfin user for each', up: 40, note: 'Which Jellyfin user each Supernova user matches.' }] },
  '07-settings-library-pages-anime': { file: '07 Settings - Library - your pages and anime', title: '07 Settings › Library',
    notes: [
      { find: 'Library Pages', up: 40, note: 'More than one page of your own: today only Documentaries; up to four.' },
      { find: 'Add a page', up: 40, note: 'Opens picture 08.' },
      { find: 'Find anime on AniList', up: 40, note: 'Anime metadata: AniList gives better names, seasons and pictures for anime than TMDB.' },
      { find: 'Episode numbers', up: 40, note: 'Seasons, or straight through (episode 1 to 1,100) as many anime count them.' },
      { find: 'Which folders are anime', up: 40, note: 'Only these folders use AniList; everything else stays on TMDB.' }] },
  '08-add-a-page-panel': { file: '08 Add a page - choose what it shows', title: '08 Add a page', notes: [
      { find: 'Kids', up: 30, note: 'Each page of your own sits in the top bar after Documentaries.' },
      { find: 'Name', up: 40, note: 'Name opens the one keyboard (picture 09).' },
      { find: 'What it shows', note: 'Folders, tags (from users and tags) and genres, in any mix; films, shows or both.' },
      { find: 'A row on Home', up: 30, note: 'Where it appears: the top bar, a row on Home, or both.' },
      { find: 'Add page', up: 30, note: 'Adds it; Customise Home and Settings › Library can reorder or remove it.' }] },
  '09-add-a-page-name': { file: '09 Add a page - naming it', title: '09 Naming the page', notes: [
      { find: 'Name the page', up: 30, note: 'The one shared keyboard, as everywhere. OK on the field or Back returns to picture 08.' }] },
  '10-settings-subtitle-presets': { file: '10 Settings - Subtitles - presets', title: '10 Subtitle presets', notes: [
      { find: 'A preset sets all the rows', up: 50, note: 'Pick a style and every row below changes at once.' },
      { find: 'Gentle for HDR', note: 'Standard, Large, Gentle for HDR (dimmer white), Cinema (yellow, lower), and My own.' },
      { find: 'Save these as a preset', up: 40, note: 'Change any row and the chip moves to My own; this saves it.' },
      { find: 'Preview · Large', note: 'The preview follows the rows as you change them.' }] },
  '11-settings-system-look-updates': { file: '11 Settings - System - look and updates', title: '11 Settings › System',
    intro: 'Note: a colour choice for the app was taken out in the Settings review (6 Nov). These are background choices only, kept within the approved look.', notes: [
      { find: 'Background', up: 40, note: 'Themes: Charcoal (today), Black, Midnight or Warm, for pages only.' },
      { find: 'Speckle on the background', up: 30, note: 'The speckle on or off.' },
      { find: 'Check for updates', up: 40, note: 'In-app updates: says whether you are up to date; Check now looks at once.' },
      { find: 'Where updates come from', up: 40, note: 'A private release page that Obtainium can also read (needs each APK published as a release: your yes).' },
      { find: 'Install', up: 30, note: 'Android always asks you to confirm an install; Supernova can\'t skip that.' }] },
  '12-home-update-and-picture-in-picture': { file: '12 Home - an update ready, and picture in picture', title: '12 Home',
    intro: 'Two ideas on one screen.', notes: [
      { find: 'Supernova 0.163.1 is ready', up: 40, note: 'When an update is found, a notice once on Home; the dot by Files stays until it is installed.' },
      { find: 'What\'s new', up: 40, note: 'Install, What\'s new (the release notes) or Later.' },
      { find: 'Tidelands · S2 E4', up: 40, note: 'Picture in picture: Home from the player keeps the episode playing small in a corner; OK on it returns full screen. (Removed in 0.157 as you found it awkward; drawn because you asked.)' }] }
};
