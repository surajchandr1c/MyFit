"use client";

import { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";

const NAV_ITEMS = [
  { id: "features", label: "Features", mobileLabel: "Features" },
  { id: "install", label: "Install Guide", mobileLabel: "Install" },
  { id: "changelog", label: "Changelog", mobileLabel: "Changelog" },
  { id: "faq", label: "FAQ", mobileLabel: "FAQ" },
];

function useScrollSpy(items: typeof NAV_ITEMS) {
  const [activeId, setActiveId] = useState<string | null>(null);
  const lockUntilRef = useRef<number>(0);

  const lockToSection = useCallback((id: string) => {
    setActiveId(id);
    lockUntilRef.current = Date.now() + 850;
  }, []);

  useEffect(() => {
    let rafId = 0;

    const computeActive = () => {
      if (Date.now() < lockUntilRef.current) return;

      const scrollY = window.scrollY;
      const viewBottom = scrollY + window.innerHeight;
      const docHeight = document.documentElement.scrollHeight;

      // At very top (Hero), no nav section is active yet.
      if (scrollY < 160) {
        setActiveId(null);
        return;
      }

      // Near bottom of page, cleanly lock onto the last section (FAQ).
      if (viewBottom >= docHeight - 60) {
        setActiveId(items[items.length - 1].id);
        return;
      }

      const probeY = scrollY + Math.min(260, window.innerHeight * 0.35);
      let current: string | null = null;
      for (const item of items) {
        const el = document.getElementById(item.id);
        if (!el) continue;
        const top = el.getBoundingClientRect().top + scrollY;
        if (probeY >= top) {
          current = item.id;
        }
      }
      setActiveId(current ?? items[0].id);
    };

    const onScroll = () => {
      cancelAnimationFrame(rafId);
      rafId = requestAnimationFrame(computeActive);
    };

    computeActive();
    window.addEventListener("scroll", onScroll, { passive: true });
    window.addEventListener("resize", onScroll, { passive: true });
    return () => {
      cancelAnimationFrame(rafId);
      window.removeEventListener("scroll", onScroll);
      window.removeEventListener("resize", onScroll);
    };
  }, [items]);

  return { activeId, lockToSection };
}

function useSlidingPill(
  containerRef: React.RefObject<HTMLElement | null>,
  itemRefs: React.MutableRefObject<Record<string, HTMLAnchorElement | null>>,
  targetId: string | null
) {
  const [pillStyle, setPillStyle] = useState<{
    left: number;
    width: number;
    visible: boolean;
  }>({ left: 0, width: 0, visible: false });

  const update = useCallback(() => {
    if (!targetId) {
      setPillStyle((prev) => ({ ...prev, visible: false }));
      return;
    }
    const el = itemRefs.current[targetId];
    const container = containerRef.current;
    if (!el || !container) return;
    setPillStyle({
      left: el.offsetLeft,
      width: el.offsetWidth,
      visible: true,
    });
  }, [containerRef, itemRefs, targetId]);

  useLayoutEffect(() => {
    update();
  }, [update]);

  useEffect(() => {
    window.addEventListener("resize", update, { passive: true });
    return () => window.removeEventListener("resize", update);
  }, [update]);

  return pillStyle;
}

export function AnimatedTopNav() {
  const { activeId, lockToSection } = useScrollSpy(NAV_ITEMS);
  const [hoveredId, setHoveredId] = useState<string | null>(null);
  const containerRef = useRef<HTMLElement | null>(null);
  const itemRefs = useRef<Record<string, HTMLAnchorElement | null>>({});

  const targetId = hoveredId ?? activeId;
  const pill = useSlidingPill(containerRef, itemRefs, targetId);

  const handleJump = (e: React.MouseEvent<HTMLAnchorElement>, id: string) => {
    const target = document.getElementById(id);
    if (target) {
      e.preventDefault();
      lockToSection(id);
      target.scrollIntoView({ behavior: "smooth", block: "start" });
      window.history.replaceState(null, "", `#${id}`);
    }
  };

  return (
    <nav
      ref={containerRef}
      aria-label="Primary navigation"
      onMouseLeave={() => setHoveredId(null)}
      className="relative hidden items-center rounded-full border border-white/10 bg-surface/80 p-1 backdrop-blur lg:flex"
    >
      {/* Single sliding emerald pill that physically glides between links */}
      <span
        aria-hidden="true"
        className="pointer-events-none absolute top-1 bottom-1 left-0 rounded-full bg-fitgreen shadow-md shadow-fitgreen/30 transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]"
        style={{
          transform: `translate3d(${pill.left}px, 0, 0)`,
          width: `${pill.width}px`,
          opacity: pill.visible ? 1 : 0,
        }}
      />

      {NAV_ITEMS.map((item) => {
        const isHighlighted = targetId === item.id;
        return (
          <a
            key={item.id}
            ref={(el) => {
              itemRefs.current[item.id] = el;
            }}
            href={`#${item.id}`}
            onMouseEnter={() => setHoveredId(item.id)}
            onClick={(e) => handleJump(e, item.id)}
            className={`relative z-10 rounded-full px-4 py-1.5 text-sm font-semibold transition-colors duration-200 ${
              isHighlighted ? "text-black" : "text-slate-300 hover:text-white"
            }`}
          >
            {item.label}
          </a>
        );
      })}
    </nav>
  );
}

export function AnimatedMobileNav() {
  const { activeId, lockToSection } = useScrollSpy(NAV_ITEMS);
  const containerRef = useRef<HTMLElement | null>(null);
  const itemRefs = useRef<Record<string, HTMLAnchorElement | null>>({});

  const pill = useSlidingPill(containerRef, itemRefs, activeId);

  const handleJump = (e: React.MouseEvent<HTMLAnchorElement>, id: string) => {
    const target = document.getElementById(id);
    if (target) {
      e.preventDefault();
      lockToSection(id);
      target.scrollIntoView({ behavior: "smooth", block: "start" });
      window.history.replaceState(null, "", `#${id}`);
    }
  };

  // Auto-center active pill smoothly on narrow phones
  useEffect(() => {
    if (!activeId) return;
    const el = itemRefs.current[activeId];
    el?.scrollIntoView({ behavior: "smooth", block: "nearest", inline: "center" });
  }, [activeId]);

  return (
    <nav
      ref={containerRef}
      aria-label="Mobile navigation"
      className="no-scrollbar relative flex items-center gap-1.5 overflow-x-auto border-t border-white/5 px-4 py-2 text-xs sm:justify-center sm:gap-2 sm:px-6 lg:hidden"
    >
      {/* Single sliding emerald pill for phone/tablet */}
      <span
        aria-hidden="true"
        className="pointer-events-none absolute top-2 bottom-2 left-0 rounded-full bg-fitgreen shadow-md shadow-fitgreen/25 transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]"
        style={{
          transform: `translate3d(${pill.left}px, 0, 0)`,
          width: `${pill.width}px`,
          opacity: pill.visible ? 1 : 0,
        }}
      />

      {NAV_ITEMS.map((item) => {
        const isActive = activeId === item.id;
        return (
          <a
            key={item.id}
            ref={(el) => {
              itemRefs.current[item.id] = el;
            }}
            href={`#${item.id}`}
            onClick={(e) => handleJump(e, item.id)}
            className={`relative z-10 shrink-0 rounded-full px-3.5 py-1.5 font-semibold transition-colors duration-200 active:scale-95 ${
              isActive
                ? "text-black"
                : "bg-surface/60 text-slate-200 hover:text-white"
            }`}
          >
            {item.mobileLabel}
          </a>
        );
      })}
    </nav>
  );
}
