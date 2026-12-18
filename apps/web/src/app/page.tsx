import { ArrowUpRight, Building2, HardHat, Layers3, ShieldCheck } from 'lucide-react';

export default function Home() {
  return (
    <main className="app-shell">
      <aside className="sidebar">
        <div className="brand">Site<span>OS</span></div>
        <div className="sidebar-content"><p className="eyebrow">Workspace</p><div className="nav-active"><Layers3 size={19} /> Overview</div></div>
        <div className="sidebar-note"><ShieldCheck size={20} /><div><strong>Foundation preview</strong><p>Not connected to your Android data.</p></div></div>
      </aside>
      <div className="main-content">
        <header className="page-header"><div><p className="eyebrow">Your workspace</p><h1>Overview<span className="heading-dot">.</span></h1></div><span className="preview-badge"><span /> Demo foundation</span></header>
        <section className="hero-grid" aria-label="Workspace introduction">
          <div className="hero-card"><div className="hero-copy"><p className="eyebrow">Built for the work ahead</p><h2>A clearer view of every site.</h2><p>Bring projects, people and finances together in one considered workspace.</p><div className="hero-tag">Web foundation <ArrowUpRight size={16} /></div></div><div className="hero-art" aria-hidden="true"><Building2 strokeWidth={0.65} /></div></div>
          <div className="intro-card"><p className="eyebrow">Getting started</p><h2>Your workspace is ready to grow<span className="heading-dot">.</span></h2><p>Project and worker workflows will be added in their respective milestones. No business records are stored in this preview.</p><div className="progress-track"><span /></div><div className="progress-label"><span>Foundation milestone</span><span>01 / 10</span></div></div>
        </section>
        <section className="modules"><div className="section-heading"><div><p className="eyebrow">At a glance</p><h2>Workspace modules</h2></div><span className="section-number">01 — 02</span></div><div className="module-grid">
          <article className="module-card"><div className="module-icon"><Building2 size={23} /></div><div><p className="module-number">01 / PROJECTS</p><h3>Projects</h3><p>Project records and progress will be available in the project management milestone.</p></div><ArrowUpRight className="module-arrow" size={19} aria-hidden="true" /></article>
          <article className="module-card"><div className="module-icon"><HardHat size={23} /></div><div><p className="module-number">02 / WORKERS</p><h3>Workers</h3><p>Worker profiles and assignments will follow in the worker management milestone.</p></div><ArrowUpRight className="module-arrow" size={19} aria-hidden="true" /></article>
        </div></section>
        <footer>Frontend preview <span>·</span> No authentication or cloud synchronization is configured.</footer>
      </div>
    </main>
  );
}
