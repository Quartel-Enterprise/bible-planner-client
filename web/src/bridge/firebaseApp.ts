import { getApps, initializeApp, type FirebaseApp } from 'firebase/app'

// Why: the public identifiers of the "Bible Planner Web" Firebase app, which every page that runs it ships anyway.
const firebaseConfig = {
  apiKey: 'AIzaSyDGt2ts8R6bl82ulr-z5jLzTOO-XvlJJEw',
  authDomain: 'bible-planner-98ad6.firebaseapp.com',
  projectId: 'bible-planner-98ad6',
  messagingSenderId: '169733566422',
  appId: '1:169733566422:web:3542938d5ec11a004a7e77',
  // Why: the web key can't read the app's remote config, so Analytics takes the GA4 stream from here.
  measurementId: 'G-NB0EFEKLPG',
}

/** The page's one Firebase app, which App Check, Crashlytics and Analytics share: a second initializeApp would throw. */
export function getFirebaseApp(): FirebaseApp {
  return getApps()[0] ?? initializeApp(firebaseConfig)
}
