import ReactDOM from 'react-dom/client';
import '../styles.css';
import './landing.css';
import { LandingPage } from './LandingPage';

// Sem StrictMode: o roteiro dispara eventos de DOM em layout effects, e a montagem dupla do modo estrito
// repetiria cada ação no desenvolvimento.
ReactDOM.createRoot(document.getElementById('root')!).render(<LandingPage />);
