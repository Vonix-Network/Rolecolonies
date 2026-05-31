/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        dark: {
          950: '#060B14',
          900: '#0B1120',
          850: '#111827',
          800: '#161D2E',
          750: '#1C2539',
          700: '#232E45',
          600: '#2E3C57',
          500: '#3A4B6A',
        },
        primary: {
          DEFAULT: '#4F8EF7',
          hover: '#3B7EEB',
          dim: '#4F8EF720',
          glow: '#4F8EF740',
        },
        accent: {
          DEFAULT: '#9B6DFF',
          hover: '#8B5CF6',
          dim: '#9B6DFF20',
          glow: '#9B6DFF40',
        },
        emerald: {
          glow: '#10B98140',
        },
        amber: {
          glow: '#F59E0B40',
        },
        rose: {
          glow: '#F43F5E40',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
        mono: ['JetBrains Mono', 'Fira Code', 'monospace'],
      },
      backgroundImage: {
        'gradient-radial': 'radial-gradient(var(--tw-gradient-stops))',
        'gradient-conic': 'conic-gradient(from 180deg at 50% 50%, var(--tw-gradient-stops))',
        'mesh-primary': 'radial-gradient(ellipse 80% 50% at 50% -20%, #4F8EF715, transparent)',
        'mesh-accent': 'radial-gradient(ellipse 80% 50% at 80% 120%, #9B6DFF10, transparent)',
      },
      boxShadow: {
        'glow-primary': '0 0 20px #4F8EF730, 0 0 60px #4F8EF710',
        'glow-accent': '0 0 20px #9B6DFF30, 0 0 60px #9B6DFF10',
        'glow-emerald': '0 0 20px #10B98130',
        'glow-amber': '0 0 20px #F59E0B30',
        'glow-rose': '0 0 20px #F43F5E30',
        'card': '0 4px 24px #00000040, inset 0 1px 0 #ffffff08',
        'card-hover': '0 8px 40px #00000060, inset 0 1px 0 #ffffff10',
        'inner-light': 'inset 0 1px 0 rgba(255,255,255,0.08)',
      },
      animation: {
        'fade-in': 'fadeIn 0.35s ease-out forwards',
        'slide-up': 'slideUp 0.4s ease-out forwards',
        'slide-in-left': 'slideInLeft 0.35s ease-out forwards',
        'pulse-slow': 'pulse 3s cubic-bezier(0.4, 0, 0.6, 1) infinite',
        'ping-slow': 'ping 2s cubic-bezier(0, 0, 0.2, 1) infinite',
        'shimmer': 'shimmer 2s linear infinite',
        'glow-pulse': 'glowPulse 2s ease-in-out infinite',
        'float': 'float 6s ease-in-out infinite',
        'number-up': 'numberUp 0.6s cubic-bezier(0.23, 1, 0.32, 1) forwards',
        'bar-fill': 'barFill 1s cubic-bezier(0.23, 1, 0.32, 1) forwards',
      },
      keyframes: {
        fadeIn: {
          '0%': { opacity: '0' },
          '100%': { opacity: '1' },
        },
        slideUp: {
          '0%': { opacity: '0', transform: 'translateY(16px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        slideInLeft: {
          '0%': { opacity: '0', transform: 'translateX(-16px)' },
          '100%': { opacity: '1', transform: 'translateX(0)' },
        },
        shimmer: {
          '0%': { backgroundPosition: '-200% 0' },
          '100%': { backgroundPosition: '200% 0' },
        },
        glowPulse: {
          '0%, 100%': { opacity: '0.6' },
          '50%': { opacity: '1' },
        },
        float: {
          '0%, 100%': { transform: 'translateY(0px)' },
          '50%': { transform: 'translateY(-8px)' },
        },
        numberUp: {
          '0%': { opacity: '0', transform: 'translateY(10px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        barFill: {
          '0%': { width: '0%' },
          '100%': { width: 'var(--bar-width)' },
        },
      },
      transitionTimingFunction: {
        'spring': 'cubic-bezier(0.23, 1, 0.32, 1)',
      },
    },
  },
  plugins: [],
}
