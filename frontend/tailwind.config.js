/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      fontFamily: {
        display: ['Bebas Neue', 'sans-serif'],
        body: ['DM Sans', 'sans-serif'],
        mono: ['JetBrains Mono', 'monospace'],
      },
      colors: {
        steam: {
          bg:       '#0e0e10',
          surface:  '#16161a',
          card:     '#1c1c21',
          border:   '#2a2a33',
          accent:   '#66c0f4',
          orange:   '#e87d0d',
          green:    '#4caf79',
          muted:    '#8f8fa3',
          text:     '#e8e8f0',
        }
      },
      animation: {
        'fade-up': 'fadeUp 0.4s ease forwards',
        'shimmer': 'shimmer 1.5s infinite',
      },
      keyframes: {
        fadeUp: {
          from: { opacity: 0, transform: 'translateY(16px)' },
          to:   { opacity: 1, transform: 'translateY(0)' },
        },
        shimmer: {
          '0%':   { backgroundPosition: '-400px 0' },
          '100%': { backgroundPosition: '400px 0' },
        }
      }
    },
  },
  plugins: [],
}