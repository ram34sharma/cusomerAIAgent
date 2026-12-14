interface HeaderProps {
  canClear: boolean;
  onClear: () => void;
}

export function Header({ canClear, onClear }: HeaderProps) {
  return (
    <header className="header">
      <div className="header__brand">
        <div className="header__logo" aria-hidden="true">A</div>
        <div>
          <h1 className="header__title">Acme Support Agent</h1>
          <p className="header__subtitle">Searches the FAQ, checks tickets, and raises tickets with your approval</p>
        </div>
      </div>
      <button type="button" className="button button--ghost" onClick={onClear} disabled={!canClear}>
        Clear conversation
      </button>
    </header>
  );
}
